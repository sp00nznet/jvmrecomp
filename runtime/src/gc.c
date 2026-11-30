/*
 * gc.c -- the heap: a conservative, stop-the-world mark-sweep collector over
 * 64 KB pages of size-classed slots (Boehm-style, our own code).
 *
 * Roots: the main thread's stack (its top down to the collection point) and
 * registers, the program's writable data and bss (every
 * static field, lifted or runtime), and the pending exception (J_EXC lives
 * in thread-local storage). Every word that points into an allocated slot
 * (interior pointers included) keeps that slot alive, and live slots are
 * scanned the same way, so no object layout is needed.
 *
 * j_alloc returns zeroed memory. A collection runs when the bytes allocated
 * since the last one pass max(64 MB, the live size after it).
 *
 * ponytail: one thread (M2 brings threads: stop them at safepoints and scan
 * their stacks); no finalizers or weak references; memory held in malloc'd
 * blocks isn't scanned, so runtime C code keeps object references on its
 * stack or in heap objects, never only in malloc'd memory.
 *
 * Define JVM_BUMP_ARENA for the old never-freeing arena at a fixed address
 * (what doomrpgrecomp's savestates snapshot).
 */
#if !defined(_WIN32) && !defined(_DEFAULT_SOURCE)
#define _DEFAULT_SOURCE        /* madvise, MAP_ANONYMOUS under -std=c11 */
#endif
#include "jvm/runtime.h"
#include <stdio.h>
#include <setjmp.h>
#ifdef _WIN32
#include <windows.h>
#else
#include <sys/mman.h>
#endif

#define PAGE_SHIFT 16
#define PAGE (1u << PAGE_SHIFT)
#define HEAP_RESERVE ((size_t)16 << 30)          /* 16 GB of address space */
#define MAX_SMALL 32768u

static size_t g_used;                            /* bytes in live + new slots */

#ifdef JVM_BUMP_ARENA
/* ---- the old bump arena (no collection) ------------------------------------ */
#define J_ARENA_CAP (256u * 1024u * 1024u)
static unsigned char *g_arena;
static void arena_init(void) {
#ifdef _WIN32
    g_arena = (unsigned char *)VirtualAlloc((void *)0x0000040000000000ull,
        J_ARENA_CAP, MEM_RESERVE | MEM_COMMIT, PAGE_READWRITE);
    if (!g_arena)
        g_arena = (unsigned char *)VirtualAlloc(NULL, J_ARENA_CAP, MEM_RESERVE | MEM_COMMIT, PAGE_READWRITE);
#endif
    if (!g_arena) g_arena = (unsigned char *)calloc(1, J_ARENA_CAP);
    if (!g_arena) j_fatal("j_alloc: arena reserve failed");
}
void *j_alloc(size_t n) {
    if (!g_arena) arena_init();
    if (n == 0) n = 1;
    n = (n + 7u) & ~(size_t)7u;
    if (g_used + n > J_ARENA_CAP) {
        char msg[96]; snprintf(msg, sizeof msg, "j_alloc out of memory (%zu bytes)", n);
        j_fatal(msg);
    }
    void *p = g_arena + g_used;
    g_used += n;
    memset(p, 0, n);
    return p;
}
unsigned char *j_arena_base(void) { return g_arena; }
size_t j_arena_used(void)         { return g_used; }
void   j_arena_set_used(size_t u) { g_used = u; }
void   j_gc_set_stack_base(void *p) { (void)p; }
void   j_gc(void) {}
size_t j_heap_used(void) { return g_used; }
#else

/* ---- pages and size classes ------------------------------------------------- */
typedef struct page {
    uint32_t size;          /* slot size; 0 = free page; for large: run length in bytes */
    uint32_t nslots;        /* 0 for a large object */
    uint32_t run;           /* large: index of the run's first page */
    uint32_t live;          /* allocated slots */
    void    *free;          /* slot free list */
    uint8_t *bits;          /* 2 bits per slot: allocated, marked */
    struct page *next_avail;/* pages of this class with free slots */
    uint8_t  large_alloc, large_mark;
} page;

static uint8_t *g_base;
static size_t g_npages, g_top;                   /* pages reserved, pages ever used */
static page *g_pages;
static size_t g_since, g_threshold = 64u << 20;
static void *g_stack_base;

static const uint32_t g_classes[] = { 16, 32, 48, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 384,
    448, 512, 640, 768, 1024, 1280, 1536, 2048, 2560, 3072, 4096, 5120, 6144, 8192, 10240, 12288,
    16384, 21760, 32768 };
#define NCLASS (sizeof g_classes / sizeof g_classes[0])
static page *g_avail[NCLASS];

static void heap_init(void) {
#ifdef _WIN32
    g_base = (uint8_t *)VirtualAlloc(NULL, HEAP_RESERVE, MEM_RESERVE, PAGE_NOACCESS);
#else
    void *m = mmap(NULL, HEAP_RESERVE, PROT_READ | PROT_WRITE,
                   MAP_PRIVATE | MAP_ANONYMOUS | MAP_NORESERVE, -1, 0);
    g_base = m == MAP_FAILED ? NULL : (uint8_t *)m;
#endif
    if (!g_base) j_fatal("gc: could not reserve the heap");
    g_npages = HEAP_RESERVE >> PAGE_SHIFT;
    g_pages = (page *)calloc(g_npages, sizeof(page));
    if (!g_pages) j_fatal("gc: out of memory for page table");
}

static void commit(size_t first, size_t n) {
#ifdef _WIN32
    if (!VirtualAlloc(g_base + (first << PAGE_SHIFT), n << PAGE_SHIFT, MEM_COMMIT, PAGE_READWRITE))
        j_fatal("gc: out of memory");
#else
    (void)first; (void)n;      /* MAP_NORESERVE pages are backed on first touch */
#endif
}

/* n contiguous free pages (first fit over the used range, then the top) */
static size_t take_pages(size_t n) {
    size_t run = 0;
    for (size_t i = 0; i < g_top; i++) {
        if (g_pages[i].size == 0) { if (++run == n) { commit(i + 1 - n, n); return i + 1 - n; } }
        else run = 0;
    }
    if (g_top + n > g_npages) j_fatal("gc: heap exhausted");
    size_t first = g_top;
    g_top += n;
    commit(first, n);
    return first;
}

static int class_of(size_t n) {
    for (unsigned c = 0; c < NCLASS; c++) if (n <= g_classes[c]) return (int)c;
    return -1;
}

static page *new_small_page(int c) {
    size_t i = take_pages(1);
    page *p = &g_pages[i];
    uint8_t *start = g_base + (i << PAGE_SHIFT);
    p->size = g_classes[c];
    p->nslots = PAGE / p->size;
    p->live = 0;
    p->bits = (uint8_t *)calloc((p->nslots * 2 + 7) / 8, 1);
    p->free = NULL;
    for (uint32_t s = p->nslots; s-- > 0; ) {   /* free list in address order */
        void **slot = (void **)(start + (size_t)s * p->size);
        *slot = p->free;
        p->free = slot;
    }
    p->next_avail = g_avail[c];
    g_avail[c] = p;
    return p;
}

#define ALLOC_BIT(p, s) ((p)->bits[(s) >> 2] & (1u << (((s) & 3) * 2)))
#define MARK_BIT(p, s)  ((p)->bits[(s) >> 2] & (2u << (((s) & 3) * 2)))
#define SET_ALLOC(p, s) ((p)->bits[(s) >> 2] |= (uint8_t)(1u << (((s) & 3) * 2)))
#define CLR_ALLOC(p, s) ((p)->bits[(s) >> 2] &= (uint8_t)~(1u << (((s) & 3) * 2)))
#define SET_MARK(p, s)  ((p)->bits[(s) >> 2] |= (uint8_t)(2u << (((s) & 3) * 2)))
#define CLR_MARK(p, s)  ((p)->bits[(s) >> 2] &= (uint8_t)~(2u << (((s) & 3) * 2)))

void *j_alloc(size_t n) {
    if (!g_base) heap_init();
    if (n == 0) n = 1;
    if (g_since > g_threshold) j_gc();
    int c = n <= MAX_SMALL ? class_of(n) : -1;
    void *mem;
    if (c >= 0) {
        page *p = g_avail[c];
        while (p && !p->free) { p = p->next_avail; g_avail[c] = p; }
        if (!p) p = new_small_page(c);
        void **slot = (void **)p->free;
        p->free = *slot;
        size_t s = ((uint8_t *)slot - (g_base + ((size_t)(p - g_pages) << PAGE_SHIFT))) / p->size;
        SET_ALLOC(p, s);
        p->live++;
        mem = slot;
        memset(mem, 0, p->size);
        g_since += p->size;
        g_used += p->size;
    } else {
        size_t pages = (n + PAGE - 1) >> PAGE_SHIFT;
        size_t first = take_pages(pages);
        for (size_t i = 0; i < pages; i++) {
            page *p = &g_pages[first + i];
            p->size = (uint32_t)(pages << PAGE_SHIFT);
            p->nslots = 0;
            p->run = (uint32_t)first;
            p->large_alloc = 1;
            p->large_mark = 0;
        }
        mem = g_base + (first << PAGE_SHIFT);
        memset(mem, 0, pages << PAGE_SHIFT);
        g_since += pages << PAGE_SHIFT;
        g_used += pages << PAGE_SHIFT;
    }
    return mem;
}

/* ---- marking ------------------------------------------------------------------ */
static void **g_mstack;
static size_t g_msp, g_mcap;

static void push(void *start, size_t len) {
    if (g_msp + 2 > g_mcap) {
        g_mcap = g_mcap ? g_mcap * 2 : 65536;
        g_mstack = (void **)realloc(g_mstack, g_mcap * sizeof(void *));
        if (!g_mstack) j_fatal("gc: out of memory for the mark stack");
    }
    g_mstack[g_msp++] = start;
    g_mstack[g_msp++] = (void *)len;
}

/* a word that may be a pointer: mark the slot it points into */
static inline void consider(uintptr_t w) {
    if (w < (uintptr_t)g_base || w >= (uintptr_t)g_base + (g_top << PAGE_SHIFT)) return;
    size_t i = (w - (uintptr_t)g_base) >> PAGE_SHIFT;
    page *p = &g_pages[i];
    if (p->size == 0) return;
    if (p->nslots == 0) {                           /* large */
        page *h = &g_pages[p->run];
        if (!h->large_alloc || h->large_mark) return;
        h->large_mark = 1;
        push(g_base + ((size_t)p->run << PAGE_SHIFT), h->size);
        return;
    }
    uint8_t *start = g_base + (i << PAGE_SHIFT);
    size_t s = (w - (uintptr_t)start) / p->size;
    if (s >= p->nslots || !ALLOC_BIT(p, s) || MARK_BIT(p, s)) return;
    SET_MARK(p, s);
    push(start + s * p->size, p->size);
}

static void scan_range(const void *lo, const void *hi) {
    uintptr_t a = ((uintptr_t)lo + sizeof(void *) - 1) & ~(uintptr_t)(sizeof(void *) - 1);
    for (; a + sizeof(void *) <= (uintptr_t)hi; a += sizeof(void *))
        consider(*(const uintptr_t *)a);
}

static void drain(void) {
    while (g_msp) {
        size_t len = (size_t)g_mstack[--g_msp];
        uint8_t *start = (uint8_t *)g_mstack[--g_msp];
        scan_range(start, start + len);
    }
}

/* the program's writable static data: every static field */
#if defined(_WIN32)
static void scan_globals(void) {
    HMODULE m = GetModuleHandleA(NULL);
    IMAGE_DOS_HEADER *dos = (IMAGE_DOS_HEADER *)m;
    IMAGE_NT_HEADERS *nt = (IMAGE_NT_HEADERS *)((uint8_t *)m + dos->e_lfanew);
    IMAGE_SECTION_HEADER *sec = IMAGE_FIRST_SECTION(nt);
    for (unsigned i = 0; i < nt->FileHeader.NumberOfSections; i++, sec++)
        if (sec->Characteristics & IMAGE_SCN_MEM_WRITE) {
            uint8_t *lo = (uint8_t *)m + sec->VirtualAddress;
            scan_range(lo, lo + sec->Misc.VirtualSize);
            drain();
        }
}
#else
extern char __data_start[], _end[];
static void scan_globals(void) { scan_range(__data_start, _end); drain(); }
#endif

/* the top of the main thread's stack */
#if defined(_WIN32)
static void *stack_top(void) {
    ULONG_PTR lo, hi;
    GetCurrentThreadStackLimits(&lo, &hi);
    return (void *)hi;
}
#else
extern void *__libc_stack_end;
static void *stack_top(void) { return __libc_stack_end; }
#endif
void j_gc_set_stack_base(void *p) { g_stack_base = p; }

#if defined(__GNUC__) || defined(__clang__)
__attribute__((noinline))
#endif
static void scan_stack(void) {
    jmp_buf regs;                       /* spill the registers onto the stack */
    setjmp(regs);
    volatile char here;
    if (!g_stack_base) g_stack_base = stack_top();
    const void *lo = (const void *)&here, *hi = g_stack_base;
    if (lo > hi) { const void *t = lo; lo = hi; hi = t; }
    scan_range(lo, hi);
    scan_range(&regs, (char *)&regs + sizeof regs);
    drain();
}

/* ---- sweeping ------------------------------------------------------------------ */
static void sweep(void) {
    size_t live = 0;
    for (unsigned c = 0; c < NCLASS; c++) g_avail[c] = NULL;
    for (size_t i = 0; i < g_top; i++) {
        page *p = &g_pages[i];
        if (p->size == 0) continue;
        if (p->nslots == 0) {
            if (p->run != i) continue;              /* not the head of its run */
            size_t pages = p->size >> PAGE_SHIFT;
            if (p->large_mark) { p->large_mark = 0; live += p->size; continue; }
            for (size_t k = 0; k < pages; k++) memset(&g_pages[i + k], 0, sizeof(page));
#ifndef _WIN32
            madvise(g_base + (i << PAGE_SHIFT), pages << PAGE_SHIFT, MADV_DONTNEED);
#endif
            continue;
        }
        uint8_t *start = g_base + (i << PAGE_SHIFT);
        p->free = NULL;
        p->live = 0;
        for (uint32_t s = p->nslots; s-- > 0; ) {
            if (ALLOC_BIT(p, s) && MARK_BIT(p, s)) { CLR_MARK(p, s); p->live++; continue; }
            CLR_ALLOC(p, s);
            void **slot = (void **)(start + (size_t)s * p->size);
            *slot = p->free;
            p->free = slot;
        }
        live += (size_t)p->live * p->size;
        if (p->live == 0) {                         /* give the page back */
            free(p->bits);
            memset(p, 0, sizeof *p);
#ifndef _WIN32
            madvise(start, PAGE, MADV_DONTNEED);
#endif
            continue;
        }
        int c = class_of(p->size);
        if (p->free) { p->next_avail = g_avail[c]; g_avail[c] = p; }
    }
    g_used = live;
}

static int g_stats = -1;
void j_gc(void) {
    if (!g_base) return;
    scan_stack();
    scan_globals();
    consider((uintptr_t)J_EXC);
    drain();
    size_t before = g_used;
    sweep();
    g_since = 0;
    g_threshold = g_used > (64u << 20) ? g_used : (64u << 20);
    if (g_stats < 0) g_stats = getenv("JVMRECOMP_STATS") != NULL;
    if (g_stats) fprintf(stderr, "jvmrecomp: gc %zu MB -> %zu MB\n", before >> 20, g_used >> 20);
}

size_t j_heap_used(void) { return g_used; }
unsigned char *j_arena_base(void) { return g_base; }
size_t j_arena_used(void) { return g_used; }
void   j_arena_set_used(size_t u) { (void)u; j_fatal("savestates need JVM_BUMP_ARENA"); }
#endif
