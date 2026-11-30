"""
reach.py -- what a program actually uses: the methods reachable from its
entry points (rapid type analysis over the lifted classes), and the runtime
surface (classes, methods, fields outside the inputs) that closure needs.

    jrecomp.py reach <jar|dir>... --entry 'pkg/Cls.name(desc)' ... [--json out.json]

Virtual and interface calls reach every override in an instantiated class
(classes that `new`, or a lambda, creates). Static field access, `new` and
static calls run the class's <clinit>. Overrides of the methods the runtime
calls back (toString, hashCode, equals, compareTo, run, compare, iterator,
...) count as reached in every instantiated class. A lambda reaches its
implementation method. Read-only.
"""

from __future__ import annotations

import json
from collections import defaultdict

import classfile
import opcodes

_CALLBACKS = {("toString", "()Ljava/lang/String;"), ("hashCode", "()I"),
              ("equals", "(Ljava/lang/Object;)Z"), ("compareTo", "(Ljava/lang/Object;)I"),
              ("run", "()V"), ("compare", "(Ljava/lang/Object;Ljava/lang/Object;)I"),
              ("iterator", "()Ljava/util/Iterator;"), ("hasNext", "()Z"),
              ("next", "()Ljava/lang/Object;"), ("close", "()V"),
              ("finalize", "()V"), ("call", "()Ljava/lang/Object;")}
_INV = {opcodes.OPCODE[n]: n for n in
        ("invokevirtual", "invokespecial", "invokestatic", "invokeinterface")}
_FIELD = {opcodes.OPCODE[n]: n for n in ("getstatic", "putstatic", "getfield", "putfield")}
_NEW = opcodes.OPCODE["new"]
_INDY = opcodes.OPCODE["invokedynamic"]
_CLS = {opcodes.OPCODE[n] for n in ("anewarray", "checkcast", "instanceof", "multianewarray")}
_LDC = {opcodes.OPCODE[n] for n in ("ldc", "ldc_w")}


def parse_entry(s: str):
    cls, rest = s.split(".", 1)
    i = rest.index("(")
    return cls, rest[:i], rest[i:]


def reach(prog, entries):
    """prog: layout.Program. Returns a report dict."""
    classes = prog.classes
    reached = set()                    # (owner, name, desc) of lifted methods
    work = []
    inst = set()                       # instantiated lifted classes
    vcalls = set()                     # (owner, name, desc) virtual call sites seen
    ext_methods, ext_classes, ext_fields = set(), set(), set()
    inited = set()
    subs = defaultdict(set)            # class -> direct subclasses/implementors (lifted)
    for c, cl in classes.items():
        for s in ([cl.super_internal] if cl.super_internal else []) + list(cl.cf.interfaces):
            subs[s].add(c)

    def supers(c):
        """c and every lifted or external supertype name."""
        out, todo = [], [c]
        while todo:
            x = todo.pop()
            if x in out:
                continue
            out.append(x)
            if x in classes:
                cl = classes[x]
                todo += ([cl.super_internal] if cl.super_internal else []) + list(cl.cf.interfaces)
        return out

    def add(key):
        if key not in reached and key[0] in classes and prog.method_layout(*key) is not None:
            reached.add(key)
            work.append(key)

    def note_ext_class(c):
        if c and c not in classes:
            ext_classes.add(c.lstrip("[").strip("L;") if c.startswith("[L") else c)

    def init(c):
        if c in inited:
            return
        inited.add(c)
        if c in classes:
            cl = classes[c]
            add((c, "<clinit>", "()V"))
            if cl.super_internal:
                init(cl.super_internal)
        else:
            note_ext_class(c)

    def dispatch_into(c, name, desc):
        """The method an instance of c runs for (name, desc), if lifted."""
        x = c
        while x in classes:
            if prog.method_layout(x, name, desc) is not None and prog.method_layout(x, name, desc).code:
                return (x, name, desc)
            x = classes[x].super_internal
        for s in supers(c):        # default methods
            if s in classes and classes[s].is_interface:
                m = prog.method_layout(s, name, desc)
                if m is not None and m.code:
                    return (s, name, desc)
        return None

    def instantiate(c):
        if c in inst or c not in classes:
            if c not in classes:
                note_ext_class(c)
            return
        inst.add(c)
        init(c)
        sts = set(supers(c))
        for (o, n, d) in list(vcalls):
            if o in sts:
                t = dispatch_into(c, n, d)
                if t:
                    add(t)
        for n, d in _CALLBACKS:
            t = dispatch_into(c, n, d)
            if t:
                add(t)
        # overrides of methods an external supertype may call back
        for s in sts:
            if s not in classes and s != "java/lang/Object":
                for m in classes[c].methods:
                    if not m.is_static and m.code and not m.name.startswith("<"):
                        add((c, m.name, m.desc))
                break

    def vcall(o, n, d):
        if (o, n, d) in vcalls:
            return
        vcalls.add((o, n, d))
        if o not in classes:
            ext_methods.add((o, n, d, False))
        for c in list(inst):
            if o in supers(c):
                t = dispatch_into(c, n, d)
                if t:
                    add(t)
        if o in classes:            # resolvable statically too (super chain)
            m = prog.resolve_method(o, n, d)
            if m is not None and m.access & classfile.ACC_PRIVATE:
                add((m.owner, n, d))

    for e in entries:
        o, n, d = parse_entry(e)
        init(o)
        add((o, n, d))

    while work:
        o, n, d = work.pop()
        ml = prog.method_layout(o, n, d)
        if ml.code is None:
            continue
        cf = classes[o].cf
        cp = cf.constant_pool
        for op, ops, _l in opcodes.iterate(ml.code.code):
            if op in _INV:
                kind = _INV[op]
                ro, rn, rd = cp.ref(ops[0])
                if kind == "invokestatic":
                    init(ro)
                    m = prog.resolve_method(ro, rn, rd)
                    if m is not None:
                        add((m.owner, rn, rd))
                    elif ro not in classes:
                        ext_methods.add((ro, rn, rd, True))
                    else:
                        add((ro, rn, rd))    # static interface method
                elif kind == "invokespecial":
                    m = prog.resolve_method(ro, rn, rd)
                    if m is not None and m.code:
                        add((m.owner, rn, rd))
                    elif ro in classes and classes[ro].is_interface:
                        add((ro, rn, rd))
                    else:
                        x = ro
                        while x in classes:
                            x = classes[x].super_internal
                        if x:
                            ext_methods.add((x, rn, rd, False))
                            note_ext_class(x)
                else:
                    vcall(ro, rn, rd)
            elif op in _FIELD:
                fo, fn, fd = cp.ref(ops[0])
                if _FIELD[op] in ("getstatic", "putstatic"):
                    init(prog.static_owner(fo, fn, fd))
                if fo not in classes:
                    ext_fields.add((fo, fn, fd))
            elif op == _NEW:
                instantiate(cp.class_name(ops[0]))
            elif op in _CLS:
                note_ext_class(cp.class_name(ops[0]))
            elif op in _LDC and cp.get(ops[0]).tag == classfile.CONSTANT_Class:
                note_ext_class(cp.class_name(ops[0]))
            elif op == _INDY:
                b, iname, idesc = cp.invoke_dynamic(ops[0])
                bm = cf.bootstrap_methods[b]
                mh = cp.method_handle(bm.method_ref)
                if mh.owner == "java/lang/invoke/LambdaMetafactory":
                    impl = cp.method_handle(bm.args[1])
                    if impl.kind == classfile.REF_newInvokeSpecial:
                        instantiate(impl.owner)
                    if impl.owner in classes:
                        init(impl.owner)
                        m = prog.resolve_method(impl.owner, impl.name, impl.desc)
                        add((m.owner if m else impl.owner, impl.name, impl.desc))
                    else:
                        ext_methods.add((impl.owner, impl.name, impl.desc,
                                         impl.kind == classfile.REF_invokeStatic))
                    iface = idesc[idesc.index(")") + 2:-1]
                    note_ext_class(iface)
    pkg = defaultdict(int)
    for (o, _n, _d) in reached:
        pkg["/".join(o.split("/")[:3])] += 1
    return {
        "entries": list(entries),
        "methods_reached": len(reached),
        "classes_reached": len({o for o, _n, _d in reached}),
        "instantiated": len(inst),
        "reached_by_package": dict(sorted(pkg.items(), key=lambda kv: -kv[1])),
        "runtime_classes": sorted(ext_classes),
        "runtime_methods": sorted("%s.%s%s%s" % (o, n, d, " static" if s else "")
                                  for o, n, d, s in ext_methods),
        "runtime_fields": sorted("%s.%s:%s" % f for f in ext_fields),
        "reached": sorted("%s.%s%s" % k for k in reached),
    }


def cmd_reach(args) -> int:
    import layout
    prog = layout.load_program(*args.inputs)
    if args.only:
        keep = {l.strip() for l in open(args.only) if l.strip()}
        keep |= {e.split(".", 1)[0] for e in args.entry}
        for c in [c for c in prog.classes if c not in keep]:
            del prog.classes[c]
    r = reach(prog, args.entry)
    print("reached: %d methods in %d classes (%d instantiated)"
          % (r["methods_reached"], r["classes_reached"], r["instantiated"]))
    for p, n in list(r["reached_by_package"].items())[:20]:
        print("  %-40s %d" % (p, n))
    print("runtime surface: %d classes, %d methods, %d fields"
          % (len(r["runtime_classes"]), len(r["runtime_methods"]), len(r["runtime_fields"])))
    by = defaultdict(int)
    for m in r["runtime_methods"]:
        by[m.split(".")[0]] += 1
    for c, n in sorted(by.items(), key=lambda kv: -kv[1])[:60]:
        print("  %-50s %d" % (c, n))
    if args.json:
        with open(args.json, "w", encoding="utf-8", newline="\n") as f:
            json.dump(r, f, indent=1)
            f.write("\n")
    return 0
