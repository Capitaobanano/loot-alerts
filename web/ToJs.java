import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.util.JavacTask;
import com.sun.tools.javac.code.*;
import com.sun.tools.javac.code.Symbol.*;
import com.sun.tools.javac.tree.*;
import com.sun.tools.javac.tree.JCTree.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import javax.tools.*;

/**
 * Translates the app's Java into JavaScript, so the web version runs the same code. It covers only the Java this app uses,
 * and stops with an error at anything else. runtime.js supplies the parts of Java and Android the app calls.
 * Usage: java ToJs.java out.js usage.txt bootclasspath skip,skip file.java...
 */
public class ToJs {
    static Set<String> skip; // classes left out: Android-only parts, and methods (Class.name) that runtime.js supplies
    static final Map<ClassSymbol, JCClassDecl> user = new LinkedHashMap<>();
    static final Map<MethodSymbol, JCMethodDecl> bodies = new LinkedHashMap<>();
    static final Set<MethodSymbol> waits = new HashSet<>();
    static final TreeSet<String> used = new TreeSet<>();
    static Types types;
    static final StringBuilder out = new StringBuilder();

    static RuntimeException no(JCTree t, String why) { return new RuntimeException(why + ": " + t + " (" + t.getClass().getSimpleName() + ") at " + where); }
    static String where = "";

    public static void main(String[] a) throws Exception {
        skip = new HashSet<>(Arrays.asList(a[3].split(",")));
        JavaCompiler jc = ToolProvider.getSystemJavaCompiler();
        StandardJavaFileManager fm = jc.getStandardFileManager(null, null, java.nio.charset.StandardCharsets.UTF_8);
        List<String> files = Arrays.asList(a).subList(4, a.length);
        JavacTask task = (JavacTask) jc.getTask(null, fm, null, Arrays.asList("-Xlint:-options", "-source", "8", "-target", "8", "-bootclasspath", a[2], "-proc:none"), null, fm.getJavaFileObjectsFromStrings(files));
        List<CompilationUnitTree> units = new ArrayList<>();
        for (CompilationUnitTree u : task.parse()) units.add(u);
        task.analyze();
        types = Types.instance(((com.sun.tools.javac.api.BasicJavacTask) task).getContext());
        for (CompilationUnitTree u : units) for (JCTree d : ((JCCompilationUnit) u).defs) if (d instanceof JCClassDecl) {
            JCClassDecl c = (JCClassDecl) d;
            if (skip.contains(c.sym.getSimpleName().toString())) continue;
            new TreeScanner() {
                public void visitClassDef(JCClassDecl k) { user.put(k.sym, k); super.visitClassDef(k); }
                public void visitMethodDef(JCMethodDecl m) { bodies.put(m.sym, m); super.visitMethodDef(m); }
            }.scan(c);
        }
        findWaits();
        List<JCClassDecl> top = new ArrayList<>();
        for (JCClassDecl c : user.values()) if (c.sym.owner.kind == Kinds.Kind.PCK || c.sym.owner.kind == Kinds.Kind.TYP && !c.sym.name.isEmpty() && c.sym.owner instanceof ClassSymbol && c.sym.isDirectlyOrIndirectlyLocal() == false) top.add(c);
        top.sort((x, y) -> depth(x.sym) - depth(y.sym));
        for (JCClassDecl c : top) { out.append(cls(c, js(c.sym))).append("\n"); }
        // Statics: defaults first, then the starting values, inner classes before outer ones.
        List<JCClassDecl> order = new ArrayList<>(top);
        order.sort((x, y) -> y.sym.flatname.toString().split("\\$").length - x.sym.flatname.toString().split("\\$").length);
        StringBuilder defaults = new StringBuilder(), starts = new StringBuilder();
        for (JCClassDecl c : order) for (JCTree d : c.defs) {
            if (d instanceof JCVariableDecl && (((JCVariableDecl) d).sym.flags() & Flags.STATIC) != 0) {
                JCVariableDecl v = (JCVariableDecl) d;
                String n = js(c.sym) + "._" + v.name;
                defaults.append(n).append("=").append(zero(v.sym.type)).append(";\n");
                if (v.init != null) { where = n; starts.append(n).append("=").append(ex(v.init, v.sym.type)).append(";\n"); }
            } else if (d instanceof JCBlock) throw no(d, "static block");
        }
        out.append(defaults).append(starts);
        Files.writeString(Path.of(a[0]), out);
        StringBuilder w = new StringBuilder();
        for (String s : used) w.append(s).append("\n");
        w.append("\nWAITS\n");
        for (MethodSymbol m : waits) if (bodies.containsKey(m)) w.append(m.owner + "." + m).append("\n");
        Files.writeString(Path.of(a[1]), w);
    }

    static int depth(ClassSymbol c) { int n = 0; for (Type t = types.supertype(c.type); t != null && t.tsym instanceof ClassSymbol && t.hasTag(TypeTag.CLASS); t = types.supertype(t)) n++; return n; }
    static boolean mine(Symbol s) { return s instanceof ClassSymbol && user.containsKey(s); }
    static boolean ours(Symbol owner) { return owner.name != null && !owner.name.contentEquals("Array") && owner.outermostClass() != null && owner.outermostClass().toString().startsWith("com.rog.lootalerts"); }

    // ---- which methods have to wait for the network or a pause ----
    static boolean starts(MethodSymbol m) {
        String s = m.owner + "." + m.name;
        return s.equals("java.lang.Thread.sleep") || s.equals("java.lang.Object.wait") || s.equals("com.rog.lootalerts.Core.Net.get");
    }
    /** The first declaration of a method, going up. */
    static MethodSymbol root(MethodSymbol m) {
        if (m.isStatic() || m.isConstructor()) return m;
        MethodSymbol best = m;
        for (Type t : types.closure(m.owner.type)) for (Symbol s : t.tsym.members().getSymbolsByName(m.name))
            if (s instanceof MethodSymbol && s != m && m.overrides(s, (TypeSymbol) m.owner, types, false)) best = (MethodSymbol) s;
        return best;
    }
    static void findWaits() {
        for (boolean more = true; more; ) {
            more = false;
            for (Map.Entry<MethodSymbol, JCMethodDecl> e : bodies.entrySet()) {
                MethodSymbol m = e.getKey();
                if (waits.contains(m)) continue;
                MethodSymbol r = root(m);
                boolean[] w = {starts(m) || ours(r.owner) && waits.contains(r)};
                if (!w[0] && e.getValue().body != null) new TreeScanner() {
                    public void visitClassDef(JCClassDecl k) { }
                    public void visitApply(JCMethodInvocation i) { w[0] |= waiting((MethodSymbol) TreeInfo.symbol(i.meth)); super.visitApply(i); }
                }.scan(e.getValue().body);
                if (w[0]) { waits.add(m); if (ours(r.owner)) waits.add(r); more = true; }
            }
        }
    }
    static boolean waiting(MethodSymbol m) { return m.owner instanceof ClassSymbol && !m.owner.toString().equals("Array") && (starts(m) || waits.contains(m) || ours(root(m).owner) && waits.contains(root(m))); }

    // ---- names ----
    static final Set<String> RESERVED = new HashSet<>(Arrays.asList("in,let,function,var,delete,typeof,with,arguments,eval,await,yield,export,debugger,async,of,document,window,name,self,location,history,screen,status,top,parent,length,event,open,close,stop,find,print".split(",")));
    static String local(Symbol s) { String n = s.name.toString(); return RESERVED.contains(n) ? n + "$" : n; }
    static String js(ClassSymbol c) {
        if (c.name.isEmpty()) throw new RuntimeException("no name");
        if (c.isDirectlyOrIndirectlyLocal()) return c.name + "$local";
        String f = c.flatname.toString();
        f = f.substring(f.lastIndexOf('.') + 1);
        if (mine(c)) return f;
        if (ours(c) && !skip.contains(c.outermostClass().getSimpleName().toString())) throw new RuntimeException("unknown class " + c);
        used.add("class " + c.flatname);
        return "$L." + f;
    }
    static String method(MethodSymbol m) {
        MethodSymbol r = root(m);
        String n = (r.isConstructor() ? "$c" : r.name.toString());
        int k = r.params().size();
        if (!mine(r.owner)) return n + (r.isConstructor() ? "" : "$" + k);
        for (Type t : types.closure(r.owner.type)) for (Symbol s : t.tsym.members().getSymbolsByName(r.name))
            if (s != r && s instanceof MethodSymbol && ((MethodSymbol) s).params().size() == k && mine(s.owner) && root((MethodSymbol) s) != r) {
                StringBuilder b = new StringBuilder(n + "$" + k);
                for (VarSymbol p : r.params()) b.append("$").append(types.erasure(p.type).toString().replaceAll(".*\\.", "").replace("[]", "s"));
                return b.toString();
            }
        return n + "$" + k;
    }
    static String zero(Type t) { return t.isPrimitive() ? t.hasTag(TypeTag.BOOLEAN) ? "false" : "0" : "null"; }

    // ---- classes ----
    static final Deque<ClassSymbol> inside = new ArrayDeque<>();
    static int level(ClassSymbol c) { int n = 0; for (ClassSymbol k : inside) { if (k == c) return inside.size() - n; n++; } throw new RuntimeException("not inside " + c + " at " + where); }

    static String cls(JCClassDecl c, String name) {
        inside.push(c.sym);
        Type sup = types.supertype(c.sym.type);
        String from = c.sym.isInterface() || !(sup.tsym instanceof ClassSymbol) || sup.tsym.toString().equals("java.lang.Object") ? "$L.Object" : js((ClassSymbol) sup.tsym);
        StringBuilder b = new StringBuilder("class " + (name == null ? "" : name + " ") + "extends " + from + " {\n");
        StringBuilder f = new StringBuilder();
        boolean inner = false;
        for (JCTree d : c.defs) if (d instanceof JCVariableDecl && (((JCVariableDecl) d).sym.flags() & Flags.STATIC) == 0) {
            JCVariableDecl v = (JCVariableDecl) d;
            where = c.sym + "." + v.name;
            inner |= v.init != null && hasClass(v.init);
            f.append("this._").append(v.name).append("=").append(v.init == null ? zero(v.sym.type) : ex(v.init, v.sym.type)).append(";");
        } else if (d instanceof JCBlock && ((JCBlock) d).flags == 0) { inner |= hasClass(d); f.append(st((JCBlock) d)); }
        if (f.length() > 0) b.append("constructor(){super();").append(inner ? "const self$" + inside.size() + "=this;" : "").append(f).append("}\n");
        for (JCTree d : c.defs) if (d instanceof JCMethodDecl) {
            JCMethodDecl m = (JCMethodDecl) d;
            if (m.body == null || skip.contains(c.sym.name + "." + m.name) ) continue;
            if (c.sym.name.isEmpty() && m.sym.isConstructor()) continue;
            if (c.sym.isEnum()) throw no(m, "enum");
            where = c.sym + "." + m.name;
            b.append(m.sym.isStatic() ? "static " : "").append(waits.contains(m.sym) ? "async " : "").append(method(m.sym)).append("(");
            for (int i = 0; i < m.params.size(); i++) b.append(i == 0 ? "" : ",").append(local(m.params.get(i).sym));
            b.append("){");
            if (!m.sym.isStatic() && hasClass(m.body)) b.append("const self$").append(inside.size()).append("=this;");
            boolean lock = (m.sym.flags() & Flags.SYNCHRONIZED) != 0 && waits.contains(m.sym);
            if (lock) b.append("const $k=await $J.enter(this);try{");
            for (JCStatement s : m.body.stats) b.append(st(s));
            if (lock) b.append("}finally{$J.exit(this,$k);}");
            if (m.sym.isConstructor()) b.append("return this;");
            b.append("}\n");
        }
        inside.pop();
        return b.append("}").toString();
    }
    static boolean hasClass(JCTree t) { boolean[] r = {false}; new TreeScanner() { public void visitClassDef(JCClassDecl k) { r[0] = true; } }.scan(t); return r[0]; }
    static boolean hasWait(JCTree t) {
        boolean[] r = {false};
        new TreeScanner() { public void visitClassDef(JCClassDecl k) { } public void visitApply(JCMethodInvocation i) { r[0] |= waiting((MethodSymbol) TreeInfo.symbol(i.meth)); super.visitApply(i); } }.scan(t);
        return r[0];
    }

    // ---- statements ----
    static int temp;
    static String block(JCStatement s) { return s instanceof JCBlock ? st(s) : "{" + st(s) + "}"; }
    static String var(JCVariableDecl v) { return local(v.sym) + (v.init == null ? "" : "=" + ex(v.init, v.sym.type)); }
    static String st(JCStatement s) {
        if (s instanceof JCBlock) { StringBuilder b = new StringBuilder("{"); for (JCStatement k : ((JCBlock) s).stats) b.append(st(k)); return b.append("}\n").toString(); }
        if (s instanceof JCVariableDecl) return "let " + var((JCVariableDecl) s) + ";\n";
        if (s instanceof JCExpressionStatement) return ex(((JCExpressionStatement) s).expr) + ";\n";
        if (s instanceof JCIf) { JCIf i = (JCIf) s; return "if(" + ex(TreeInfo.skipParens(i.cond)) + ")" + block(i.thenpart) + (i.elsepart == null ? "" : "else " + (i.elsepart instanceof JCIf ? st(i.elsepart) : block(i.elsepart))); }
        if (s instanceof JCReturn) { JCReturn r = (JCReturn) s; return "return" + (r.expr == null ? "" : " " + ex(r.expr)) + ";\n"; }
        if (s instanceof JCForLoop) {
            JCForLoop f = (JCForLoop) s;
            StringBuilder b = new StringBuilder("for(");
            for (int i = 0; i < f.init.size(); i++) {
                JCStatement k = f.init.get(i);
                b.append(i == 0 ? k instanceof JCVariableDecl ? "let " : "" : ",").append(k instanceof JCVariableDecl ? var((JCVariableDecl) k) : ex(((JCExpressionStatement) k).expr));
            }
            b.append(";").append(f.cond == null ? "" : ex(f.cond)).append(";");
            for (int i = 0; i < f.step.size(); i++) b.append(i == 0 ? "" : ",").append(ex(f.step.get(i).expr));
            return b.append(")").append(block(f.body)).toString();
        }
        if (s instanceof JCEnhancedForLoop) { JCEnhancedForLoop f = (JCEnhancedForLoop) s; return "for(let " + local(f.var.sym) + " of " + ex(f.expr) + ")" + block(f.body); }
        if (s instanceof JCWhileLoop) return "while(" + ex(TreeInfo.skipParens(((JCWhileLoop) s).cond)) + ")" + block(((JCWhileLoop) s).body);
        if (s instanceof JCDoWhileLoop) return "do" + block(((JCDoWhileLoop) s).body) + "while(" + ex(TreeInfo.skipParens(((JCDoWhileLoop) s).cond)) + ");\n";
        if (s instanceof JCBreak) return "break" + (((JCBreak) s).label == null ? "" : " " + ((JCBreak) s).label) + ";\n";
        if (s instanceof JCContinue) return "continue" + (((JCContinue) s).label == null ? "" : " " + ((JCContinue) s).label) + ";\n";
        if (s instanceof JCLabeledStatement) return ((JCLabeledStatement) s).label + ":" + st(((JCLabeledStatement) s).body);
        if (s instanceof JCThrow) return "throw " + ex(((JCThrow) s).expr) + ";\n";
        if (s instanceof JCSkip) return ";";
        if (s instanceof JCClassDecl) { JCClassDecl c = (JCClassDecl) s; return cls(c, js(c.sym)) + ";\n"; }
        if (s instanceof JCSynchronized) {
            JCSynchronized y = (JCSynchronized) s;
            if (!hasWait(y.body)) return st(y.body);
            String o = "$o" + ++temp, k = "$k" + temp;
            return "{const " + o + "=" + ex(TreeInfo.skipParens(y.lock)) + "," + k + "=await $J.enter(" + o + ");try" + st(y.body) + "finally{$J.exit(" + o + "," + k + ");}}\n";
        }
        if (s instanceof JCSwitch) {
            JCSwitch w = (JCSwitch) s;
            StringBuilder b = new StringBuilder("switch(" + ex(TreeInfo.skipParens(w.selector)) + "){");
            for (JCCase c : w.cases) {
                if (c.labels.size() != 1) throw no(s, "case labels");
                JCCaseLabel l = c.labels.head;
                b.append(l instanceof JCConstantCaseLabel ? "case " + ex(((JCConstantCaseLabel) l).expr) + ":" : "default:");
                for (JCStatement k : c.stats) b.append(st(k));
            }
            return b.append("}\n").toString();
        }
        if (s instanceof JCTry) {
            JCTry t = (JCTry) s;
            if (!t.resources.isEmpty()) throw no(s, "resources");
            StringBuilder b = new StringBuilder("try").append(st(t.body));
            if (!t.catchers.isEmpty()) {
                String e = "$e" + ++temp;
                b.append("catch(").append(e).append("){").append(e).append("=$J.ex(").append(e).append(");");
                for (JCCatch c : t.catchers) {
                    b.append("if(");
                    List<JCExpression> k = c.param.vartype instanceof JCTypeUnion ? new ArrayList<>(((JCTypeUnion) c.param.vartype).alternatives) : Collections.singletonList(c.param.vartype);
                    for (int i = 0; i < k.size(); i++) b.append(i == 0 ? "" : "||").append(e).append(" instanceof ").append(js((ClassSymbol) k.get(i).type.tsym));
                    b.append("){let ").append(local(c.param.sym)).append("=").append(e).append(";").append(st(c.body)).append("}else ");
                }
                b.append("throw ").append(e).append(";}\n");
            }
            if (t.finalizer != null) b.append("finally").append(st(t.finalizer));
            return b.toString();
        }
        throw no(s, "statement");
    }

    // ---- expressions ----
    static boolean is(Type t, TypeTag... k) { for (TypeTag x : k) if (t.hasTag(x)) return true; return false; }
    static boolean whole(Type t) { return is(t, TypeTag.INT, TypeTag.LONG, TypeTag.SHORT, TypeTag.BYTE, TypeTag.CHAR); }
    static boolean str(Type t) { return t.tsym != null && t.tsym.toString().equals("java.lang.String"); }

    static String constant(Object v, Type t) {
        if (v instanceof String) return quote((String) v);
        if (is(t, TypeTag.BOOLEAN)) return ((Integer) v) != 0 ? "true" : "false";
        if (v instanceof Character) return String.valueOf((int) (Character) v);
        if (v instanceof Double || v instanceof Float) { double d = v instanceof Float ? Double.parseDouble(v.toString()) : (Double) v; return Double.isNaN(d) ? "NaN" : Double.isInfinite(d) ? d > 0 ? "Infinity" : "(-Infinity)" : d < 0 ? "(" + d + ")" : d == Math.rint(d) && Math.abs(d) < 1e15 ? String.valueOf((long) d) : String.valueOf(d); }
        String s = v.toString();
        return s.startsWith("-") ? "(" + s + ")" : s;
    }
    static String quote(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) b.append(c == '"' ? "\\\"" : c == '\\' ? "\\\\" : c == '\n' ? "\\n" : c == '\r' ? "\\r" : c == '\t' ? "\\t" : c < 32 || c > 126 ? String.format("\\u%04x", (int) c) : String.valueOf(c));
        return b.append("\"").toString();
    }
    /** An expression as part of a text. */
    static String txt(JCExpression e) {
        String s = ex(e);
        if (e.type.constValue() != null && str(e.type)) return s;
        if (is(e.type, TypeTag.CHAR)) return "String.fromCharCode(" + s + ")";
        if (is(e.type, TypeTag.DOUBLE, TypeTag.FLOAT)) return "$J.d(" + s + ")";
        if (str(e.type) || e.type.isPrimitive()) return s;
        return "$J.str(" + s + ")";
    }
    /** With the narrowing Java does by itself when a value is stored. */
    static String ex(JCExpression e, Type to) { return ex(e); }

    static String me(Symbol member) {
        int n = inside.size();
        for (ClassSymbol c : inside) {
            if (c.isSubClass(member.owner, types)) return n == inside.size() ? "this" : "self$" + n;
            n--;
        }
        throw new RuntimeException("no owner for " + member + " at " + where);
    }
    static String cast(String s, Type from, Type to) {
        if (!to.isPrimitive()) return s;
        if (is(from, TypeTag.DOUBLE, TypeTag.FLOAT) || !from.isPrimitive()) {
            if (is(to, TypeTag.INT)) return "$J.toInt(" + s + ")";
            if (is(to, TypeTag.LONG)) return "$J.toLong(" + s + ")";
            return s;
        }
        if (is(to, TypeTag.INT) && is(from, TypeTag.LONG)) return "((" + s + ")|0)";
        if (is(to, TypeTag.CHAR)) return "((" + s + ")&65535)";
        if (is(to, TypeTag.BYTE)) return "((" + s + ")<<24>>24)";
        return s;
    }
    static String op(JCTree.Tag tag) {
        switch (tag) {
            case PLUS: return "+"; case MINUS: return "-"; case MUL: return "*"; case DIV: return "/"; case MOD: return "%";
            case AND: return "&&"; case OR: return "||"; case BITAND: return "&"; case BITOR: return "|"; case BITXOR: return "^";
            case SL: return "<<"; case SR: return ">>"; case USR: return ">>>";
            case LT: return "<"; case GT: return ">"; case LE: return "<="; case GE: return ">="; case EQ: return "==="; case NE: return "!==";
            default: throw new RuntimeException("operator " + tag);
        }
    }
    static String two(JCTree.Tag tag, String a, String b, Type t, Type left, Type right) {
        if (is(t, TypeTag.BOOLEAN) && (tag == JCTree.Tag.BITAND || tag == JCTree.Tag.BITOR || tag == JCTree.Tag.BITXOR)) return tag == JCTree.Tag.BITXOR ? "(" + a + "!==" + b + ")" : "!!(" + a + op(tag) + b + ")";
        if (tag == JCTree.Tag.DIV && whole(t)) return "$J.div(" + a + "," + b + ")";
        if (tag == JCTree.Tag.MUL && is(t, TypeTag.INT)) return "Math.imul(" + a + "," + b + ")";
        return "(" + a + op(tag) + b + ")";
    }

    static String ex(JCExpression e) {
        if (e instanceof JCParens) return "(" + ex(((JCParens) e).expr) + ")";
        if (e instanceof JCLiteral) return ((JCLiteral) e).value == null ? "null" : constant(((JCLiteral) e).value, e.type);
        if (e instanceof JCIdent) {
            JCIdent i = (JCIdent) e;
            if (i.name.contentEquals("this")) return "this";
            if (i.sym instanceof ClassSymbol) return js((ClassSymbol) i.sym);
            if (i.sym.owner instanceof ClassSymbol) {
                if (i.sym instanceof VarSymbol && ((VarSymbol) i.sym).getConstValue() != null) return constant(((VarSymbol) i.sym).getConstValue(), i.sym.type);
                if (i.sym.isStatic()) return js((ClassSymbol) i.sym.owner) + "." + field(i.sym);
                return me(i.sym) + "." + field(i.sym);
            }
            return local(i.sym);
        }
        if (e instanceof JCFieldAccess) {
            JCFieldAccess f = (JCFieldAccess) e;
            if (f.name.contentEquals("class")) return js((ClassSymbol) f.selected.type.tsym);
            if (f.name.contentEquals("this")) { int n = level((ClassSymbol) f.selected.type.tsym); return n == inside.size() ? "this" : "self$" + n; }
            if (f.sym instanceof ClassSymbol) return js((ClassSymbol) f.sym);
            if (f.sym instanceof VarSymbol && ((VarSymbol) f.sym).getConstValue() != null) return constant(((VarSymbol) f.sym).getConstValue(), f.sym.type);
            if (f.name.contentEquals("length") && f.selected.type.hasTag(TypeTag.ARRAY)) return ex(f.selected) + ".length";
            if (f.sym.isStatic()) return js((ClassSymbol) f.sym.owner) + "." + field(f.sym);
            return ex(f.selected) + "." + field(f.sym);
        }
        if (e instanceof JCBinary) {
            JCBinary b = (JCBinary) e;
            if (str(b.type)) return "(" + txt(b.lhs) + "+" + txt(b.rhs) + ")";
            return two(b.getTag(), ex(b.lhs), ex(b.rhs), b.type, b.lhs.type, b.rhs.type);
        }
        if (e instanceof JCUnary) {
            JCUnary u = (JCUnary) e;
            String a = ex(u.arg);
            switch (u.getTag()) {
                case NOT: return "!" + a; case NEG: return "(-" + a + ")"; case POS: return a; case COMPL: return "(~" + a + ")";
                case PREINC: return "++" + a; case PREDEC: return "--" + a; case POSTINC: return a + "++"; case POSTDEC: return a + "--";
                default: throw no(e, "unary");
            }
        }
        if (e instanceof JCAssign) return ex(((JCAssign) e).lhs) + "=" + ex(((JCAssign) e).rhs, ((JCAssign) e).lhs.type);
        if (e instanceof JCAssignOp) {
            JCAssignOp o = (JCAssignOp) e;
            String l = ex(o.lhs);
            if (l.contains("++") || l.contains("--")) throw no(e, "side effect");
            if (str(o.lhs.type)) return l + "+=" + txt(o.rhs);
            Type r = o.operator.type.getReturnType();
            return l + "=" + cast(two(o.getTag().noAssignOp(), l, ex(o.rhs), r, o.lhs.type, o.rhs.type), r, types.unboxedTypeOrType(o.lhs.type));
        }
        if (e instanceof JCConditional) { JCConditional c = (JCConditional) e; return "(" + ex(c.cond) + "?" + ex(c.truepart) + ":" + ex(c.falsepart) + ")"; }
        if (e instanceof JCTypeCast) { JCTypeCast c = (JCTypeCast) e; return cast(ex(c.expr), c.expr.type, c.clazz.type); }
        if (e instanceof JCInstanceOf) { JCInstanceOf i = (JCInstanceOf) e; Type t = i.pattern.type; return str(t) ? "(typeof " + ex(i.expr) + "==='string')" : "(" + ex(i.expr) + " instanceof " + js((ClassSymbol) t.tsym) + ")"; }
        if (e instanceof JCArrayAccess) return ex(((JCArrayAccess) e).indexed) + "[" + ex(((JCArrayAccess) e).index) + "]";
        if (e instanceof JCNewArray) {
            JCNewArray n = (JCNewArray) e;
            if (n.elems != null) { StringBuilder b = new StringBuilder("["); for (JCExpression x : n.elems) b.append(b.length() == 1 ? "" : ",").append(ex(x)); return b.append("]").toString(); }
            StringBuilder b = new StringBuilder("$J.arr([");
            Type t = n.type;
            for (int i = 0; i < n.dims.size(); i++) { b.append(i == 0 ? "" : ",").append(ex(n.dims.get(i))); t = types.elemtype(t); }
            return b.append("],").append(zero(t)).append(")").toString();
        }
        if (e instanceof JCNewClass) {
            JCNewClass n = (JCNewClass) e;
            MethodSymbol c = (MethodSymbol) n.constructor;
            if (n.def != null) return "new (" + cls(n.def, null) + ")().$c(" + args(n.args, c, n.varargsElement) + ")";
            if (mine(c.owner) && !c.owner.isStatic() && c.owner.owner instanceof ClassSymbol && !((ClassSymbol) c.owner).isDirectlyOrIndirectlyLocal()) throw no(e, "inner class with an outer object");
            if (!mine(c.owner)) used.add("new " + c.owner + c);
            return "new " + js((ClassSymbol) c.owner) + "()." + method(c) + "(" + args(n.args, c, n.varargsElement) + ")";
        }
        if (e instanceof JCMethodInvocation) return call((JCMethodInvocation) e);
        throw no(e, "expression");
    }
    static String field(Symbol s) { if (!mine(s.owner)) { used.add("field " + s.owner + "." + s.name); return s.name.toString(); } return "_" + s.name; }

    static String args(List<JCExpression> a, MethodSymbol m, Type spread) {
        StringBuilder b = new StringBuilder();
        boolean lib = !ours(m.owner);
        int fixed = spread == null ? a.size() : m.params().size() - 1;
        for (int i = 0; i < a.size(); i++) {
            b.append(i == 0 ? "" : ",");
            if (i == fixed) b.append("[");
            JCExpression x = a.get(i);
            Type want = i < m.params().size() ? m.params().get(i).type : null;
            b.append(lib && is(x.type, TypeTag.CHAR) ? "String.fromCharCode(" + ex(x) + ")"
                    : lib && want != null && is(want, TypeTag.DOUBLE, TypeTag.FLOAT) && (m.name.contentEquals("append") || m.name.contentEquals("valueOf") && str(m.owner.type) || m.name.contentEquals("toString")) ? "$J.d(" + ex(x) + ")" : ex(x));
        }
        if (spread != null) b.append(a.size() <= fixed ? (a.isEmpty() ? "[]" : ",[]") : "]");
        return b.toString();
    }

    static final Set<String> ANY = new HashSet<>(Arrays.asList("equals", "hashCode", "toString", "compareTo", "length", "charAt", "isEmpty"));
    static String call(JCMethodInvocation i) {
        MethodSymbol m = (MethodSymbol) TreeInfo.symbol(i.meth);
        if (i.meth instanceof JCFieldAccess && ((JCFieldAccess) i.meth).selected.type.hasTag(TypeTag.ARRAY)) return ex(((JCFieldAccess) i.meth).selected) + ".slice()";
        String a = args(i.args, m, i.varargsElement);
        String n = method(m);
        String own = m.owner.toString();
        if (!ours(root(m).owner)) used.add(own + "." + n + (m.isStatic() ? " static" : ""));
        if (m.isConstructor()) { // this(...) or super(...)
            boolean sup = TreeInfo.name(i.meth).contentEquals("super");
            return (sup ? "super." : "this.") + n + "(" + a + ")";
        }
        String wait = waiting(m) ? "await " : "";
        String to;
        JCExpression on = i.meth instanceof JCFieldAccess ? ((JCFieldAccess) i.meth).selected : null;
        if (own.equals("java.lang.Object") && (m.name.contentEquals("wait") || m.name.contentEquals("notifyAll"))) return "(" + wait + "$J." + m.name + "(" + ex(on) + (a.isEmpty() ? "" : "," + a) + "))";
        if (m.isStatic()) to = js((ClassSymbol) m.owner);
        else if (on == null) to = me(m);
        else if (on instanceof JCIdent && ((JCIdent) on).name.contentEquals("super")) to = "super";
        else {
            Type t = on.type;
            boolean box = types.unboxedType(t) != Type.noType && !types.unboxedType(t).hasTag(TypeTag.NONE);
            String tn = types.erasure(t).tsym.toString();
            if (t.hasTag(TypeTag.ARRAY) && m.name.contentEquals("clone")) return ex(on) + ".slice()";
            if (str(t) || box) return "$S." + n + "(" + ex(on) + (a.isEmpty() ? "" : "," + a) + ")";
            if (ANY.contains(m.name.toString()) && (tn.equals("java.lang.Object") || tn.equals("java.lang.CharSequence") || tn.equals("java.lang.Comparable") || t.hasTag(TypeTag.TYPEVAR))) return "$S." + n + "(" + ex(on) + (a.isEmpty() ? "" : "," + a) + ")";
            to = ex(on);
        }
        String s = to + "." + n + "(" + a + ")";
        return wait.isEmpty() ? s : "(" + wait + s + ")";
    }
}
