/*
 * threads.c -- java.lang.Thread on OS threads, object monitors
 * (synchronized, wait/notify), thread-safe class initialization, the
 * runtime's own lock, and stopping the world for the collector.
 *
 *  - Threads: one OS thread per started java.lang.Thread (Win32 threads or
 *    pthreads). Each registers a `jthr` (its Thread object, its stack range,
 *    its pending-exception slot) in a list the collector walks.
 *  - Monitors: Java objects carry no lock word, so a monitor lives in a
 *    table keyed by the object's address (the heap never moves objects).
 *    Each is a mutex + condition variable with an owner and a recursion
 *    count; the collector drops the entries of dead, unlocked objects.
 *  - Class init (JVMS 5.5): per-class state, one global lock/condvar for the
 *    state changes only; <clinit> itself runs unlocked, so two threads
 *    initializing different classes never wait on each other.
 *  - Stop the world: the collecting thread suspends every other registered
 *    thread (SuspendThread + GetThreadContext on Windows, a signal handler
 *    that parks on POSIX) and scans their stacks and registers
 *    conservatively. No safepoint polls in lifted code.
 *
 * Inline mode: a host that runs the program cooperatively in one thread
 * (doomrpgrecomp's J2ME games: Thread.start() runs run() inline and sleep()
 * pumps the window through j_on_idle) gets the old behaviour. The default,
 * J_THREADS_AUTO, picks inline mode when the host installed j_on_idle.
 *
 * ponytail: volatile and the clinit fast path assume x86-64's ordering (TSO);
 * an ARM64 port needs acquire loads there.
 */
#if !defined(_WIN32) && !defined(_GNU_SOURCE)
#define _GNU_SOURCE
#endif
#include "jvm/runtime.h"
#include <stdio.h>
#ifdef _WIN32
#include <windows.h>
#else
#include <pthread.h>
#include <signal.h>
#include <semaphore.h>
#include <errno.h>
#include <time.h>
#include <setjmp.h>
#include <sched.h>
#include <unistd.h>
#endif

int j_thread_mode = J_THREADS_AUTO;
static int inline_mode(void) {
    return j_thread_mode == J_THREADS_INLINE || (j_thread_mode == J_THREADS_AUTO && j_on_idle);
}

/* ---- platform: mutex, condition variable ------------------------------------ */
#ifdef _WIN32
typedef SRWLOCK mx_t;
typedef CONDITION_VARIABLE cv_t;
#define MX_INIT SRWLOCK_INIT
#define CV_INIT CONDITION_VARIABLE_INIT
static void mx_init(mx_t *m) { InitializeSRWLock(m); }
static void cv_init(cv_t *c) { InitializeConditionVariable(c); }
static void mx_lock(mx_t *m) { AcquireSRWLockExclusive(m); }
static void mx_unlock(mx_t *m) { ReleaseSRWLockExclusive(m); }
static void cv_signal(cv_t *c) { WakeConditionVariable(c); }
static void cv_broadcast(cv_t *c) { WakeAllConditionVariable(c); }
static void cv_wait(cv_t *c, mx_t *m, jlong ms) {      /* ms < 0: forever */
    SleepConditionVariableSRW(c, m, ms < 0 ? INFINITE : (DWORD)(ms > 0x7fffffff ? 0x7fffffff : ms), 0);
}
#else
typedef pthread_mutex_t mx_t;
typedef pthread_cond_t cv_t;
#define MX_INIT PTHREAD_MUTEX_INITIALIZER
#define CV_INIT PTHREAD_COND_INITIALIZER
static void mx_init(mx_t *m) { pthread_mutex_init(m, NULL); }
static void cv_init(cv_t *c) { pthread_cond_init(c, NULL); }
static void mx_lock(mx_t *m) { pthread_mutex_lock(m); }
static void mx_unlock(mx_t *m) { pthread_mutex_unlock(m); }
static void cv_signal(cv_t *c) { pthread_cond_signal(c); }
static void cv_broadcast(cv_t *c) { pthread_cond_broadcast(c); }
static void cv_wait(cv_t *c, mx_t *m, jlong ms) {
    if (ms < 0) { pthread_cond_wait(c, m); return; }
    struct timespec ts;
    clock_gettime(CLOCK_REALTIME, &ts);
    ts.tv_sec += (time_t)(ms / 1000);
    ts.tv_nsec += (long)(ms % 1000) * 1000000L;
    if (ts.tv_nsec >= 1000000000L) { ts.tv_sec++; ts.tv_nsec -= 1000000000L; }
    pthread_cond_timedwait(c, m, &ts);
}
#endif

/* ---- the thread registry ------------------------------------------------------ */
typedef struct jmon jmon;
typedef struct jthr {
    struct jthr   *next;
    ThreadObj     *obj;
    jthread_state *tls;             /* its pending-exception slot */
    void          *stack_hi;        /* top of its stack */
    void *volatile stack_lo;        /* where a suspended thread stopped */
    int            running;         /* registered, stack known: the GC stops it */
    mx_t           sleep_mx;        /* sleep/join: woken by interrupt() */
    cv_t           sleep_cv;
#ifdef _WIN32
    HANDLE         h;
    CONTEXT        ctx;             /* registers at suspension */
#else
    pthread_t      pt;
    jmp_buf        regs;            /* registers at suspension */
#endif
} jthr;

static mx_t g_reg = MX_INIT;        /* the registry; join's condition */
static cv_t g_reg_cv = CV_INIT;
static jthr *g_threads;
static J_TLS jthr *t_self;
static jlong g_next_id = 2;         /* 1 is main */
static int g_nondaemon;             /* started non-daemon threads still alive */
static ThreadObj g_main_obj;        /* in data: the collector scans it */

static jthr *new_jthr(ThreadObj *obj) {
    jthr *t = (jthr *)calloc(1, sizeof *t);
    if (!t) j_fatal("threads: out of memory");
    t->obj = obj;
    mx_init(&t->sleep_mx);
    cv_init(&t->sleep_cv);
    return t;
}

static void *my_stack_hi(void) {
#ifdef _WIN32
    ULONG_PTR lo, hi;
    GetCurrentThreadStackLimits(&lo, &hi);
    return (void *)hi;
#else
    pthread_attr_t a;
    void *addr; size_t size;
    if (pthread_getattr_np(pthread_self(), &a) != 0) return NULL;
    pthread_attr_getstack(&a, &addr, &size);
    pthread_attr_destroy(&a);
    return (char *)addr + size;
#endif
}

#ifndef _WIN32
static void install_suspend_handlers(void);
#endif

#if defined(__GLIBC__)
#include <execinfo.h>
/* JVMRECOMP_TRACE: a crash prints the C stack (link with -rdynamic for the
 * lifted method names) */
static void on_crash(int sig) {
    void *pcs[48];
    int n = backtrace(pcs, 48);
    fprintf(stderr, "jvmrecomp: signal %d\n", sig);
    backtrace_symbols_fd(pcs, n, 2);
    signal(sig, SIG_DFL);
    raise(sig);
}
#endif

/* the main thread: registered by j_runtime_init (j_threads_init) */
void j_threads_init(void) {
    if (t_self) return;
#if defined(__GLIBC__)
    if (getenv("JVMRECOMP_TRACE")) { signal(SIGSEGV, on_crash); signal(SIGBUS, on_crash); }
#endif
    if (!g_main_obj.hdr.cls) {
        g_main_obj.hdr.cls = &CLASS_java_lang_Thread;
        g_main_obj.id = 1;
        g_main_obj.priority = 5;
    }
    jthr *t = new_jthr(&g_main_obj);
    t->tls = &j_thr;
    t->stack_hi = my_stack_hi();
#ifdef _WIN32
    DuplicateHandle(GetCurrentProcess(), GetCurrentThread(), GetCurrentProcess(), &t->h,
                    0, FALSE, DUPLICATE_SAME_ACCESS);
#else
    t->pt = pthread_self();
    install_suspend_handlers();
#endif
    g_main_obj.native = t;
    t_self = t;
    mx_lock(&g_reg);
    t->next = g_threads; g_threads = t;
    t->running = 1;
    mx_unlock(&g_reg);
}

extern jref j_default_uncaught_handler;
jlong m_java_lang_System__nanoTime____J(void);
static jlong now_ms(void) { return m_java_lang_System__nanoTime____J() / 1000000; }
static char *dup_cstr(const char *s) {
    size_t n = strlen(s) + 1;
    char *d = (char *)malloc(n);
    if (d) memcpy(d, s, n);
    return d;
}

static jthr *self(void) {
    if (!t_self) j_threads_init();     /* a host that skipped j_runtime_init */
    return t_self;
}

void *j_thread_stack_hi(void) { return t_self ? t_self->stack_hi : NULL; }

/* ---- the runtime's own recursive lock (caches: interned strings, Class
 * objects, array classes, itables) --------------------------------------------- */
static mx_t g_rt = MX_INIT;
static jthr *volatile g_rt_owner;
static int g_rt_count;
void j_rt_lock(void) {
    jthr *me = self();
    if (g_rt_owner == me) { g_rt_count++; return; }
    mx_lock(&g_rt);
    g_rt_owner = me; g_rt_count = 1;
}
void j_rt_unlock(void) {
    if (--g_rt_count == 0) { g_rt_owner = NULL; mx_unlock(&g_rt); }
}

/* ---- class initialization ------------------------------------------------------ */
static mx_t g_init = MX_INIT;
static cv_t g_init_cv = CV_INIT;
/* 1: run the <clinit> now (then call j_clinit_end); 0: done, or this thread
 * is already running it (a recursive request returns at once, JVMS 5.5) */
int j_clinit_begin(j_clinit_state *cs) {
    jthr *me = self();
    mx_lock(&g_init);
    for (;;) {
        if (cs->st == 2) { mx_unlock(&g_init); return 0; }
        if (cs->st == 0) { cs->st = 1; cs->owner = me; mx_unlock(&g_init); return 1; }
        if (cs->owner == me) { mx_unlock(&g_init); return 0; }
        cv_wait(&g_init_cv, &g_init, -1);
    }
}
void j_clinit_end(j_clinit_state *cs) {
    mx_lock(&g_init);
    cs->st = 2; cs->owner = NULL;
    cv_broadcast(&g_init_cv);
    mx_unlock(&g_init);
}

/* ---- monitors ------------------------------------------------------------------- */
struct jmon {
    jmon          *next;
    const void    *obj;
    jthr *volatile owner;
    int            count;
    int            waiters;     /* in wait() */
    struct jwaiter *wq;         /* waiters not yet notified, oldest first */
    int            entering;    /* between the table lookup and owning it */
    mx_t           m;
    cv_t           cv;
};
static mx_t g_mtab_lock = MX_INIT;
static jmon **g_mtab;
static size_t g_mcap, g_mn;

static size_t mhash(const void *o) {
    uintptr_t h = (uintptr_t)o >> 4;
    h ^= h >> 17; h *= 0x9E3779B97F4A7C15ull; h ^= h >> 29;
    return (size_t)h;
}

/* the monitor of o, made on first use; counted as entering until dropped */
static jmon *mon_get(const void *o) {
    mx_lock(&g_mtab_lock);
    if (g_mn * 2 >= g_mcap) {
        size_t nc = g_mcap ? g_mcap * 2 : 1024;
        jmon **nt = (jmon **)calloc(nc, sizeof *nt);
        if (!nt) j_fatal("monitors: out of memory");
        for (size_t i = 0; i < g_mcap; i++)
            for (jmon *m = g_mtab[i], *n; m; m = n) {
                n = m->next;
                size_t k = mhash(m->obj) & (nc - 1);
                m->next = nt[k]; nt[k] = m;
            }
        free(g_mtab); g_mtab = nt; g_mcap = nc;
    }
    size_t k = mhash(o) & (g_mcap - 1);
    jmon *m = g_mtab[k];
    while (m && m->obj != o) m = m->next;
    if (!m) {
        m = (jmon *)calloc(1, sizeof *m);
        if (!m) j_fatal("monitors: out of memory");
        m->obj = o;
        mx_init(&m->m); cv_init(&m->cv);
        m->next = g_mtab[k]; g_mtab[k] = m;
        g_mn++;
    }
    m->entering++;
    mx_unlock(&g_mtab_lock);
    return m;
}
static void mon_put(jmon *m) {
    mx_lock(&g_mtab_lock); m->entering--; mx_unlock(&g_mtab_lock);
}
/* a monitor this thread owns, or NULL (no lookup cost when unowned) */
static jmon *mon_find(const void *o) {
    mx_lock(&g_mtab_lock);
    jmon *m = g_mcap ? g_mtab[mhash(o) & (g_mcap - 1)] : NULL;
    while (m && m->obj != o) m = m->next;
    mx_unlock(&g_mtab_lock);
    return m;
}

void j_monitor_enter(jref o) {
    if (J_UNLIKELY(!o)) { j_throw_npe(); return; }
    jthr *me = self();
    jmon *m = mon_get(o);
    if (m->owner == me) { m->count++; mon_put(m); return; }
    mx_lock(&m->m);
    m->owner = me; m->count = 1;
    mon_put(m);
}

static void imse(const char *msg) {
    j_throw_class(&CLASS_java_lang_IllegalMonitorStateException, msg);
}

void j_monitor_exit(jref o) {
    if (J_UNLIKELY(!o)) { j_throw_npe(); return; }
    jmon *m = mon_find(o);
    if (!m || m->owner != t_self) { imse("current thread is not owner"); return; }
    if (--m->count == 0) { m->owner = NULL; mx_unlock(&m->m); }
}

static int take_interrupt(jthr *t) {
    if (t->obj && t->obj->interrupted) { t->obj->interrupted = 0; return 1; }
    return 0;
}
static void throw_interrupted(void) {
    j_throw_class(&CLASS_java_lang_InterruptedException, NULL);
}

/* wait/notify: each waiter queues a node on the monitor; notify marks the
 * oldest one, notifyAll all of them, so a notify wakes exactly the waiters
 * that were waiting when it ran. Waits sleep in slices of at most 100 ms to
 * see interrupt() (ponytail: interrupt latency up to 100 ms; wake the thread
 * through its monitor when that matters). */
typedef struct jwaiter { struct jwaiter *next; int notified; } jwaiter;
static void mon_wait(jref o, jlong ms) {
    if (J_UNLIKELY(!o)) { j_throw_npe(); return; }
    if (ms < 0) { j_throw_class(&CLASS_java_lang_IllegalArgumentException, "timeout value is negative"); return; }
    jthr *me = self();
    jmon *m = mon_find(o);
    if (!m || m->owner != me) { imse("current thread is not owner"); return; }
    if (take_interrupt(me)) { throw_interrupted(); return; }
    int saved = m->count;
    jwaiter w = { NULL, 0 };
    jwaiter **tail = &m->wq;
    while (*tail) tail = &(*tail)->next;
    *tail = &w;
    m->owner = NULL; m->count = 0; m->waiters++;
    jlong end = now_ms() + ms;
    for (;;) {
        if (w.notified || me->obj->interrupted) break;
        jlong slice = 100;
        if (ms) { jlong left = end - now_ms(); if (left <= 0) break; if (left < slice) slice = left; }
        cv_wait(&m->cv, &m->m, slice);
    }
    if (!w.notified)                     /* timed out or interrupted: leave the queue */
        for (jwaiter **pp = &m->wq; *pp; pp = &(*pp)->next)
            if (*pp == &w) { *pp = w.next; break; }
    m->waiters--;
    m->owner = me; m->count = saved;
    if (take_interrupt(me)) throw_interrupted();
}
static void mon_notify(jref o, int all) {
    if (J_UNLIKELY(!o)) { j_throw_npe(); return; }
    jmon *m = mon_find(o);
    if (!m || m->owner != t_self) { imse("current thread is not owner"); return; }
    if (!m->wq) return;
    do {
        jwaiter *w = m->wq;
        m->wq = w->next;
        w->notified = 1;
    } while (all && m->wq);
    cv_broadcast(&m->cv);
}

void m_java_lang_Object__wait____V(jref o) {
    if (inline_mode()) { if (j_on_idle) j_on_idle(0); return; }
    mon_wait(o, 0);
}
void m_java_lang_Object__wait__J__V(jref o, jlong ms) {
    if (inline_mode()) { if (j_on_idle) j_on_idle((int)ms); return; }
    mon_wait(o, ms);
}
void m_java_lang_Object__wait__JI__V(jref o, jlong ms, jint ns) {
    m_java_lang_Object__wait__J__V(o, ms + (ns > 0 && ms == 0));
}
void m_java_lang_Object__notify____V(jref o) { if (!inline_mode()) mon_notify(o, 0); }
void m_java_lang_Object__notifyAll____V(jref o) { if (!inline_mode()) mon_notify(o, 1); }

/* collector hook (world stopped, table locked): drop monitors of dead
 * objects nobody holds, waits on or is entering; freed after the world restarts */
static jmon *g_dead_mons;
void j_monitors_lock(void) { mx_lock(&g_mtab_lock); }
void j_monitors_prune(int (*live)(const void *)) {
    for (size_t i = 0; i < g_mcap; i++)
        for (jmon **pp = &g_mtab[i]; *pp; ) {
            jmon *m = *pp;
            if (!m->owner && !m->waiters && !m->entering && !live(m->obj)) {
                *pp = m->next; g_mn--;
                m->next = g_dead_mons; g_dead_mons = m;
            } else pp = &m->next;
        }
}
void j_monitors_unlock(void) {
    jmon *d = g_dead_mons;
    g_dead_mons = NULL;
    mx_unlock(&g_mtab_lock);
    while (d) { jmon *n = d->next; free(d); d = n; }   /* pthread mutexes need no destroy here */
}

/* ---- stopping the world -------------------------------------------------------- */
#ifndef _WIN32
#define SIG_SUSPEND SIGXCPU
#define SIG_RESUME  SIGXFSZ
static sem_t g_ack;
static volatile sig_atomic_t g_world_gen;

static void suspend_handler(int sig) {
    (void)sig;
    int e = errno;
    jthr *t = t_self;
    if (!t) { errno = e; return; }
    int gen = g_world_gen;
    setjmp(t->regs);
    volatile char here;
    t->stack_lo = (void *)&here;
    sem_post(&g_ack);
    sigset_t mask;
    sigfillset(&mask);
    sigdelset(&mask, SIG_RESUME);
    while (g_world_gen == gen) sigsuspend(&mask);
    errno = e;
}
static void resume_handler(int sig) { (void)sig; }

static void install_suspend_handlers(void) {
    static int done;
    if (done) return;
    done = 1;
    sem_init(&g_ack, 0, 0);
    struct sigaction sa;
    memset(&sa, 0, sizeof sa);
    sa.sa_flags = SA_RESTART;
    sigfillset(&sa.sa_mask);
    sa.sa_handler = suspend_handler;
    sigaction(SIG_SUSPEND, &sa, NULL);
    sa.sa_handler = resume_handler;
    sigdelset(&sa.sa_mask, SIG_RESUME);
    sigaction(SIG_RESUME, &sa, NULL);
}
#endif

static int g_stopped;
/* the collector, holding the heap lock: stop every other running thread */
void j_threads_stop_world(void) {
    jthr *me = self();
    mx_lock(&g_reg);
    g_stopped = 0;
#ifdef _WIN32
    for (jthr *t = g_threads; t; t = t->next) {
        if (t == me || !t->running) continue;
        if (SuspendThread(t->h) == (DWORD)-1) continue;
        t->ctx.ContextFlags = CONTEXT_INTEGER | CONTEXT_CONTROL;
        GetThreadContext(t->h, &t->ctx);           /* waits for the suspension */
#if defined(_M_X64) || defined(__x86_64__)
        t->stack_lo = (void *)t->ctx.Rsp;
#else
        t->stack_lo = (void *)(uintptr_t)t->ctx.Esp;
#endif
        g_stopped++;
    }
#else
    for (jthr *t = g_threads; t; t = t->next) {
        if (t == me || !t->running) continue;
        if (pthread_kill(t->pt, SIG_SUSPEND) == 0) g_stopped++;
    }
    for (int i = 0; i < g_stopped; i++)
        while (sem_wait(&g_ack) != 0 && errno == EINTR) {}
#endif
}

/* scan every stopped thread's stack and registers, and every thread's
 * Thread object and pending exception */
void j_threads_scan(void (*range)(const void *lo, const void *hi), void (*word)(uintptr_t)) {
    jthr *me = t_self;
    for (jthr *t = g_threads; t; t = t->next) {
        word((uintptr_t)t->obj);
        if (t->tls) word((uintptr_t)t->tls->exc);
        if (t == me || !t->running || !t->stack_lo) continue;
        range(t->stack_lo, t->stack_hi);
#ifdef _WIN32
        range(&t->ctx, (char *)&t->ctx + sizeof t->ctx);
#else
        range(&t->regs, (char *)&t->regs + sizeof t->regs);
#endif
    }
}

void j_threads_start_world(void) {
    jthr *me = t_self;
#ifdef _WIN32
    for (jthr *t = g_threads; t; t = t->next)
        if (t != me && t->running && t->stack_lo) { t->stack_lo = NULL; ResumeThread(t->h); }
#else
    g_world_gen++;
    for (jthr *t = g_threads; t; t = t->next)
        if (t != me && t->running && t->stack_lo) { t->stack_lo = NULL; pthread_kill(t->pt, SIG_RESUME); }
#endif
    mx_unlock(&g_reg);
}

/* ---- java.lang.Thread ------------------------------------------------------------- */
static int g_unnamed;               /* "Thread-<n>": only unnamed threads count */
static jref default_name(void) {
    char b[32];
    mx_lock(&g_reg);
    int n = g_unnamed++;
    mx_unlock(&g_reg);
    snprintf(b, sizeof b, "Thread-%d", n);
    return j_string_from_utf8(b, -1);
}
static void thread_setup(jref this_, jref runnable, jref name) {
    ThreadObj *t = (ThreadObj *)this_;
    mx_lock(&g_reg);
    t->id = g_next_id++;
    mx_unlock(&g_reg);
    t->runnable = runnable;
    t->name = name ? name : default_name();
    t->priority = 5;
    ThreadObj *cur = (ThreadObj *)self()->obj;
    t->daemon = cur ? cur->daemon : 0;
}
void m_java_lang_Thread___init_____V(jref t) { thread_setup(t, 0, 0); }
void m_java_lang_Thread___init___Ljava_lang_Runnable__V(jref t, jref r) { thread_setup(t, r, 0); }
void m_java_lang_Thread___init___Ljava_lang_String__V(jref t, jref n) { thread_setup(t, 0, n); }
void m_java_lang_Thread___init___Ljava_lang_RunnableLjava_lang_String__V(jref t, jref r, jref n) { thread_setup(t, r, n); }
void m_java_lang_Thread___init___Ljava_lang_ThreadGroupLjava_lang_Runnable__V(jref t, jref g, jref r) { (void)g; thread_setup(t, r, 0); }
void m_java_lang_Thread___init___Ljava_lang_ThreadGroupLjava_lang_String__V(jref t, jref g, jref n) { (void)g; thread_setup(t, 0, n); }
void m_java_lang_Thread___init___Ljava_lang_ThreadGroupLjava_lang_RunnableLjava_lang_String__V(jref t, jref g, jref r, jref n) { (void)g; thread_setup(t, r, n); }
void m_java_lang_Thread___init___Ljava_lang_ThreadGroupLjava_lang_RunnableLjava_lang_StringJ__V(jref t, jref g, jref r, jref n, jlong s) { (void)g; (void)s; thread_setup(t, r, n); }

void m_java_lang_Thread__run____V(jref this_) {
    jref r = ((ThreadObj *)this_)->runnable;
    if (!r) return;
    typedef void (*runfn)(jref);
    ((runfn)j_vfind(r->cls, "run", "()V"))(r);
}

static void report_uncaught(jthr *t) {
    jref ex = J_EXC;
    J_EXC = NULL;
    /* Thread.getUncaughtExceptionHandler()/the default one: the handler a
     * program set, else print like the JVM does */
    jref h = t->obj ? t->obj->handler : 0;
    if (!h) h = j_default_uncaught_handler;
    if (h) {
        typedef void (*hfn)(jref, jref, jref);
        hfn f = (hfn)j_vfind_opt(h->cls, "uncaughtException", "(Ljava/lang/Thread;Ljava/lang/Throwable;)V");
        if (f) { f(h, (jref)t->obj, ex); J_EXC = NULL; return; }
    }
    J_EXC = ex;
    j_uncaught_report();
}

#ifdef _WIN32
static DWORD WINAPI thread_main(LPVOID arg)
#else
static void *thread_main(void *arg)
#endif
{
    jthr *t = (jthr *)arg;
    t_self = t;
    t->tls = &j_thr;
    t->stack_hi = my_stack_hi();
    mx_lock(&g_reg);
    t->running = 1;
    mx_unlock(&g_reg);
    jref o = (jref)t->obj;
    typedef void (*runfn)(jref);
    ((runfn)j_vfind(o->cls, "run", "()V"))(o);
    if (J_EXC) report_uncaught(t);
    fflush(stdout);
    mx_lock(&g_reg);
    t->running = 0;
    for (jthr **pp = &g_threads; *pp; pp = &(*pp)->next)
        if (*pp == t) { *pp = t->next; break; }
    t->obj->alive = 0;
    t->obj->native = NULL;
    if (!t->obj->daemon) g_nondaemon--;
    cv_broadcast(&g_reg_cv);
    mx_unlock(&g_reg);
#ifdef _WIN32
    CloseHandle(t->h);
#endif
    free(t);
#ifdef _WIN32
    return 0;
#else
    return NULL;
#endif
}

void m_java_lang_Thread__start____V(jref this_) {
    ThreadObj *o = (ThreadObj *)this_;
    if (inline_mode()) {
        /* one cooperative thread: run() inline; an exception escaping it
         * ends the program, as one in the game's only thread would */
        typedef void (*runfn)(jref);
        ((runfn)j_vfind(this_->cls, "run", "()V"))(this_);
        if (J_EXC) j_uncaught();
        return;
    }
    self();
    if (o->started) { j_throw_class(&CLASS_java_lang_IllegalThreadStateException, NULL); return; }
    o->started = 1;
    jthr *t = new_jthr(o);
    mx_lock(&g_reg);
    o->alive = 1;
    o->native = t;
    if (!o->daemon) g_nondaemon++;
    t->next = g_threads; g_threads = t;          /* keeps o alive until it ends */
    mx_unlock(&g_reg);
    int ok;
#ifdef _WIN32
    t->h = CreateThread(NULL, 64u << 20, thread_main, t, STACK_SIZE_PARAM_IS_A_RESERVATION, NULL);
    ok = t->h != NULL;
#else
    pthread_attr_t a;
    pthread_attr_init(&a);
    pthread_attr_setstacksize(&a, 64u << 20);   /* deep lifted frames */
    pthread_attr_setdetachstate(&a, PTHREAD_CREATE_DETACHED);
    ok = pthread_create(&t->pt, &a, thread_main, t) == 0;
    pthread_attr_destroy(&a);
#endif
    if (!ok) j_fatal("Thread.start: could not create an OS thread");
}

jref m_java_lang_Thread__currentThread____Ljava_lang_Thread(void) { return (jref)self()->obj; }

static void sleep_ms(jthr *me, jlong ms, int interruptible) {
    mx_lock(&me->sleep_mx);
    if (ms <= 0) { mx_unlock(&me->sleep_mx);
#ifdef _WIN32
        SwitchToThread();
#else
        sched_yield();
#endif
        return; }
    jlong end = now_ms() + ms;
    for (;;) {
        if (interruptible && me->obj->interrupted) break;
        jlong left = end - now_ms();
        if (left <= 0) break;
        cv_wait(&me->sleep_cv, &me->sleep_mx, left);
    }
    mx_unlock(&me->sleep_mx);
}
void m_java_lang_Thread__sleep__J__V(jlong ms) {
    if (inline_mode()) { if (j_on_idle) j_on_idle((int)ms); return; }
    if (ms < 0) { j_throw_class(&CLASS_java_lang_IllegalArgumentException, "timeout value is negative"); return; }
    jthr *me = self();
    if (take_interrupt(me)) { throw_interrupted(); return; }
    sleep_ms(me, ms, 1);
    if (take_interrupt(me)) throw_interrupted();
}
void m_java_lang_Thread__sleep__JI__V(jlong ms, jint ns) { m_java_lang_Thread__sleep__J__V(ms + (ns > 0 && ms == 0)); }
void m_java_lang_Thread__yield____V(void) {
    if (inline_mode()) { if (j_on_idle) j_on_idle(0); return; }
    sleep_ms(self(), 0, 0);
}
void m_java_lang_Thread__onSpinWait____V(void) { m_java_lang_Thread__yield____V(); }

static void join_ms(jref this_, jlong ms) {
    ThreadObj *o = (ThreadObj *)this_;
    if (inline_mode()) return;                   /* ran inline; already done */
    jthr *me = self();
    jlong end = now_ms() + ms;
    mx_lock(&g_reg);
    while (o->alive) {
        if (me->obj->interrupted) break;
        jlong left = ms ? end - now_ms() : -1;
        if (ms && left <= 0) break;
        cv_wait(&g_reg_cv, &g_reg, ms ? left : 100);   /* 100: re-check interrupts */
    }
    mx_unlock(&g_reg);
    if (take_interrupt(me)) throw_interrupted();
}
void m_java_lang_Thread__join____V(jref t) { join_ms(t, 0); }
void m_java_lang_Thread__join__J__V(jref t, jlong ms) { join_ms(t, ms); }

void m_java_lang_Thread__interrupt____V(jref this_) {
    ThreadObj *o = (ThreadObj *)this_;
    o->interrupted = 1;
    mx_lock(&g_reg);                 /* o->native stays valid while we hold it */
    jthr *t = (jthr *)o->native;
    if (t) {
        mx_lock(&t->sleep_mx); cv_broadcast(&t->sleep_cv); mx_unlock(&t->sleep_mx);
    }
    cv_broadcast(&g_reg_cv);
    mx_unlock(&g_reg);
}
jint m_java_lang_Thread__isInterrupted____Z(jref t) { return ((ThreadObj *)t)->interrupted; }
jint m_java_lang_Thread__interrupted____Z(void) { return take_interrupt(self()); }
jint m_java_lang_Thread__isAlive____Z(jref t) {
    ThreadObj *o = (ThreadObj *)t;
    return o == &g_main_obj ? 1 : o->alive;
}
jint m_java_lang_Thread__isDaemon____Z(jref t) { return ((ThreadObj *)t)->daemon; }
void m_java_lang_Thread__setDaemon__Z__V(jref t, jint d) {
    ThreadObj *o = (ThreadObj *)t;
    if (o->started) { j_throw_class(&CLASS_java_lang_IllegalThreadStateException, NULL); return; }
    o->daemon = d != 0;
}
jref m_java_lang_Thread__getName____Ljava_lang_String(jref t) {
    jref n = ((ThreadObj *)t)->name;
    return n ? n : j_strlit("main");
}
void m_java_lang_Thread__setName__Ljava_lang_String__V(jref t, jref n) {
    if (!n) { j_throw_npe(); return; }
    ((ThreadObj *)t)->name = n;
}
jlong m_java_lang_Thread__getId____J(jref t) { return ((ThreadObj *)t)->id; }
jlong m_java_lang_Thread__threadId____J(jref t) { return ((ThreadObj *)t)->id; }
jint m_java_lang_Thread__getPriority____I(jref t) { return ((ThreadObj *)t)->priority; }
void m_java_lang_Thread__setPriority__I__V(jref t, jint p) {
    if (p < 1 || p > 10) { j_throw_class(&CLASS_java_lang_IllegalArgumentException, NULL); return; }
    ((ThreadObj *)t)->priority = p;     /* ponytail: not passed to the OS scheduler */
}
jref m_java_lang_Thread__getStackTrace____aLjava_lang_StackTraceElement(jref t) {
    (void)t; return j_anewarray(0, 0);
}
jref j_default_uncaught_handler;     /* in data: scanned */
void m_java_lang_Thread__setUncaughtExceptionHandler__Ljava_lang_Thread_UncaughtExceptionHandler__V(jref t, jref h) {
    ((ThreadObj *)t)->handler = h;
}
jref m_java_lang_Thread__getUncaughtExceptionHandler____Ljava_lang_Thread_UncaughtExceptionHandler(jref t) {
    return ((ThreadObj *)t)->handler;
}
void m_java_lang_Thread__setDefaultUncaughtExceptionHandler__Ljava_lang_Thread_UncaughtExceptionHandler__V(jref h) {
    j_default_uncaught_handler = h;
}
jint m_java_lang_Thread__holdsLock__Ljava_lang_Object__Z(jref o) {
    if (!o) { j_throw_npe(); return 0; }
    jmon *m = mon_find(o);
    return m && m->owner == t_self;
}

/* the current thread's name, for "Exception in thread ..." (malloc'd) */
char *j_thread_name_cstr(void) {
    jthr *t = t_self;
    jref n = t && t->obj ? t->obj->name : 0;
    return n ? j_string_to_cstr(n) : dup_cstr("main");
}

/* main() returned: the program ends when its non-daemon threads have */
void j_threads_wait_nondaemon(void) {
    if (inline_mode() || !t_self) return;
    mx_lock(&g_reg);
    while (g_nondaemon > 0) cv_wait(&g_reg_cv, &g_reg, -1);
    mx_unlock(&g_reg);
}

/* ---- java.lang.Runtime: shutdown hooks, processors -------------------------------- */
/* Hooks run at exit (System.exit or the end of main), one after another on
 * the exiting thread. ponytail: the JVM starts them concurrently. */
static jref g_hooks[64];            /* in data: scanned */
static int g_nhooks, g_hooks_ran;
static void run_hooks(void) {
    if (g_hooks_ran) return;
    g_hooks_ran = 1;
    for (int i = 0; i < g_nhooks; i++) {
        jref h = g_hooks[i];
        if (!h) continue;
        jref saved = J_EXC;
        J_EXC = NULL;
        typedef void (*runfn)(jref);
        ((runfn)j_vfind(h->cls, "run", "()V"))(h);
        J_EXC = saved;
    }
    fflush(stdout);
}
void m_java_lang_Runtime__addShutdownHook__Ljava_lang_Thread__V(jref rt, jref t) {
    (void)rt;
    if (!t) { j_throw_npe(); return; }
    j_rt_lock();
    if (g_nhooks == 0) atexit(run_hooks);
    if (g_nhooks < (int)(sizeof g_hooks / sizeof g_hooks[0])) g_hooks[g_nhooks++] = t;
    j_rt_unlock();
}
jint m_java_lang_Runtime__removeShutdownHook__Ljava_lang_Thread__Z(jref rt, jref t) {
    (void)rt;
    int found = 0;
    j_rt_lock();
    for (int i = 0; i < g_nhooks; i++) if (g_hooks[i] == t) { g_hooks[i] = NULL; found = 1; }
    j_rt_unlock();
    return found;
}
jint m_java_lang_Runtime__availableProcessors____I(jref rt) {
    (void)rt;
#ifdef _WIN32
    SYSTEM_INFO si; GetSystemInfo(&si); return (jint)si.dwNumberOfProcessors;
#else
    long n = sysconf(_SC_NPROCESSORS_ONLN); return n > 0 ? (jint)n : 1;
#endif
}
jlong m_java_lang_Runtime__maxMemory____J(jref rt) { (void)rt; return (jlong)16 << 30; }
void m_java_lang_Runtime__gc____V(jref rt) { (void)rt; j_gc(); }
void m_java_lang_System__gc____V(void) { j_gc(); }
void m_java_lang_Runtime__exit__I__V(jref rt, jint code) { (void)rt; fflush(stdout); exit(code); }
void m_java_lang_Runtime__halt__I__V(jref rt, jint code) { (void)rt; fflush(stdout); _Exit(code); }

/* Runtime.exec: lifted programs don't start processes (the server only
 * probes the OS this way). ponytail: always an IOException, as when the
 * program is missing. */
static jref no_exec(jref rt, jref cmd) {
    (void)rt; (void)cmd;
    j_throw_class(&CLASS_java_io_IOException, "Cannot run program: jvmrecomp starts no processes");
    return 0;
}
jref m_java_lang_Runtime__exec__Ljava_lang_String__Ljava_lang_Process(jref rt, jref c) { return no_exec(rt, c); }
jref m_java_lang_Runtime__exec__aLjava_lang_String__Ljava_lang_Process(jref rt, jref c) { return no_exec(rt, c); }
