package rs.ac.bg.etf.pp1;

import org.apache.log4j.Logger;
import rs.ac.bg.etf.pp1.ast.*;
import rs.etf.pp1.symboltable.Tab;
import rs.etf.pp1.symboltable.concepts.Obj;
import rs.etf.pp1.symboltable.concepts.Struct;

import java.util.*;

/**
 * Walks the AST produced by the parser, populating the symbol table and
 * checking every context condition from the MJ language spec. Each
 * Designator/Expr-family node stashes its resolved {@code Obj}/{@code Struct}
 * on itself ({@code node.obj} / {@code node.struct}) as it is visited
 * bottom-up, so parent nodes can read their children's results directly.
 */
public class SemAnalyzer extends VisitorAdaptor {

    private boolean errorDetected = false;
    int nVars;
    private Obj currentProg;
    private Obj currentMethod;
    private Struct currentType;
    private Integer constant;
    private Struct constantType;
    private final Struct booleanType = Tab.find("boolean").getType();
    private Obj mainMethod;

    private Obj currentEnumTypeObj = null;
    private String currentEnumName = null;
    private int enumNextValue = 0;
    private Integer enumAssignedValue = null;
    private final Set<Integer> enumUsedValues = new HashSet<>();
    private boolean enumScopeOpened = false;

    private boolean returnHappened;
    private boolean returnWithValue;

    private int loopCnt = 0;
    private int switchDepth = 0;
    private HashSet<Integer> caseLabels = null;

    // map statement: hidden loop-index local created here (while the enclosing
    // method's scope is still open) so codegen's `enter` sees it in the local
    // count; stashed here since DesignatorStatement nodes carry no .obj field
    // of their own, and codegen runs as a separate pass over the same AST.
    private int mapCounter = 0;
    /** Hidden loop-index {@code Obj} for each map statement, keyed by AST node
     *  identity so {@link CodeGenerator} can retrieve it in its own pass. */
    public static final Map<SyntaxNode, Obj> mapLoopVars = new IdentityHashMap<>();
    // Tab.find(ident) isn't re-resolvable during the codegen pass (scopes are
    // already closed by then), so stash the resolved ident Obj here too.
    /** Resolved {@code ident} variable {@code Obj} for each map statement. */
    public static final Map<SyntaxNode, Obj> mapIdentVars = new IdentityHashMap<>();

    /** Accumulates a call's target and actual-argument types while its
     *  {@code ActPars} are visited, between {@code CallStart} and {@code CallEnd}. */
    private static class CallFrame {
        Obj target;
        ArrayList<Struct> args = new ArrayList<>();
        CallFrame() {}
    }

    private final Deque<CallFrame> callStack = new ArrayDeque<>();

    Logger log = Logger.getLogger(getClass());

    /** Records a semantic error and logs it, with the source line if known. */
    public void report_error(String message, SyntaxNode info) {
        errorDetected = true;
        StringBuilder msg = new StringBuilder(message);
        int line = (info == null) ? 0: info.getLine();
        if (line != 0)
            msg.append(" at line ").append(line);
        log.error(msg.toString());
    }

    /** Logs an informational message, with the source line if known. */
    public void report_info(String message, SyntaxNode info) {
        StringBuilder msg = new StringBuilder(message);
        int line = (info == null) ? 0: info.getLine();
        if (line != 0)
            msg.append(" at line ").append(line);
        log.info(msg.toString());
    }

    /** True if no semantic error has been reported so far. */
    public boolean passed() {
        return !errorDetected;
    }

    // ---- helpers ----

    /**
     * Checks a call to one of the predeclared standard procedures
     * ({@code chr}/{@code ord}/{@code len}) by name, since they have no
     * regular formal-parameter list to validate against. Returns false (and
     * does nothing) if {@code target} isn't one of them, so the caller falls
     * through to ordinary user-method argument checking.
     */
    private boolean checkStandardCall(Obj target, ArrayList<Struct> args, SyntaxNode where) {
        if (target == null || target == Tab.noObj) return false;

        String name = target.getName();
        int got = (args == null) ? 0 : args.size();

        if ("chr".equals(name)) {
            if (got != 1) {
                report_error("chr expects exactly 1 argument", where);
                return true;
            }
            Struct a0 = args.get(0);
            if (!equiv(a0, Tab.intType)) {
                report_error("chr(e): e must be of type int (got " + typeToString(a0) + ")", where);
            }
            return true;
        }

        if ("ord".equals(name)) {
            if (got != 1) {
                report_error("ord expects exactly 1 argument", where);
                return true;
            }
            Struct a0 = args.get(0);
            if (!equiv(a0, Tab.charType)) {
                report_error("ord(c): c must be of type char (got " + typeToString(a0) + ")", where);
            }
            return true;
        }

        if ("len".equals(name)) {
            if (got != 1) {
                report_error("len expects exactly 1 argument", where);
                return true;
            }
            Struct a0 = args.get(0);
            if (a0 == null || a0 == Tab.noType) return true; // already reported above
            if (a0.getKind() != Struct.Array) {
                report_error("len(a): a must be an array (got " + typeToString(a0) + ")", where);
            }
            return true;
        }

        return false;
    }

    /** Type equivalence: same type, or arrays whose element types are
     *  themselves equivalent (recursively). Used wherever the spec calls for
     *  "the same type" rather than assignment-compatibility. */
    private boolean equiv(Struct a, Struct b) {
        if (a == null || b == null) return false;
        if (a == Tab.noType || b == Tab.noType) return false;

        if (a.getKind() == Struct.Array && b.getKind() == Struct.Array) {
            return equiv(a.getElemType(), b.getElemType());
        }
        return a.equals(b);
    }

    /** Renders a type for error messages. */
    private String typeToString(Struct t) {
        if (t == null || t == Tab.noType) return "notype";
        if (t == Tab.intType) return "int";
        if (t == Tab.charType) return "char";
        if (t == booleanType) return "boolean";

        if (t.getKind() == Struct.Array) {
            return typeToString(t.getElemType()) + "[]";
        }

        if (t.getKind() == Struct.Enum) {
            for (Obj o : Tab.currentScope().values()) {
                if (o.getKind() == Obj.Type && o.getType() == t) return o.getName();
            }
            return "enum";
        }

        return "type(kind=" + t.getKind() + ")";
    }

    // ---- program ----

    /** Inserts the program name as a `Prog` symbol and opens its global scope. */
    @Override
    public void visit(ProgramName programName) {
        currentProg = Tab.insert(Obj.Prog, programName.getI1(), Tab.noType);
        Tab.openScope();
    }

    /** Closes the global scope and requires a parameterless `main` to exist. */
    @Override
    public void visit(Program program) {
        this.nVars = Tab.currentScope().getnVars();
        Tab.chainLocalSymbols(currentProg);
        Tab.closeScope();
        currentProg = null;
        if (mainMethod == null || mainMethod.getLevel() > 0) {
            report_error("Method 'main' is not defined", program);
        }
    }

    // ---- constants ----

    /** `const Type ident = value;` */
    @Override
    public void visit(ConstDecl constDecl) {
        Obj con = Tab.currentScope().findSymbol(constDecl.getI2());

        if (con == null || con == Tab.noObj) {
            if (constantType == null) {
                report_error("Internal error: constant has no type", constDecl);
                return;
            }
            if (constantType.assignableTo(currentType)) {
                con = Tab.insert(Obj.Con, constDecl.getI2(), currentType);
                if (con != null) con.setAdr(constant);
            } else {
                report_error("Incompatible types", constDecl);
            }
        } else {
            report_error("Constant '" + constDecl.getI2() + "' already exists", constDecl);
        }
    }

    @Override
    public void visit(Constant_num constantNum) {
        constant = constantNum.getN1();
        constantType = Tab.intType;
    }

    @Override
    public void visit(Constant_char constantChar) {
        constant = Integer.valueOf(constantChar.getC1());
        constantType = Tab.charType;
    }

    @Override
    public void visit(Constant_bool constantBool) {
        constant = constantBool.getB1();
        constantType = booleanType;
    }

    /** Additional `, ident = value` in a multi-constant `const` declaration. */
    @Override
    public void visit(ConstInitMore_comma constInitMore) {
        String name = constInitMore.getI1();
        Obj con = Tab.currentScope().findSymbol(name);
        if (con == null || con == Tab.noObj) {
            if (constantType == null) {
                report_error("Internal error: constant has no type", constInitMore);
                return;
            }
            if (constantType.assignableTo(currentType)) {
                con = Tab.insert(Obj.Con, name, currentType);
                if (con != null) con.setAdr(constant);
            } else {
                report_error("Incompatible types for constant '" + name + "'", constInitMore);
            }
        } else {
            report_error("Constant '" + name + "' already exists", constInitMore);
        }
    }

    // ---- types ----

    @Override
    public void visit(Type_bool typeBool) {
        Obj typeBoolObj = Tab.find("boolean");
        if (typeBoolObj == Tab.noObj) {
            report_error("Unknown type", typeBool);
            currentType = Tab.noType;
        } else if (typeBoolObj.getKind() != Obj.Type) {
            report_error("'" + typeBool + "' is not a type", typeBool);
            currentType = Tab.noType;
        } else {
            currentType = typeBoolObj.getType();
        }
    }

    @Override
    public void visit(Type_int typeInt) {
        Obj typeIntObj = Tab.find("int");
        if (typeIntObj == Tab.noObj) {
            report_error("Unknown type", typeInt);
            typeInt.struct = currentType = Tab.noType;
        } else if (typeIntObj.getKind() != Obj.Type) {
            report_error("'" + typeInt + "' is not a type", typeInt);
            typeInt.struct = currentType = Tab.noType;
        } else {
            typeInt.struct = currentType = typeIntObj.getType();
        }
    }

    @Override
    public void visit(Type_char typeChar) {
        Obj typeCharObj = Tab.find("char");
        if (typeCharObj == Tab.noObj) {
            report_error("Unknown type", typeChar);
            typeChar.struct = currentType = Tab.noType;
        } else if (typeCharObj.getKind() != Obj.Type) {
            report_error("'" + typeChar + "' is not a type", typeChar);
            typeChar.struct = currentType = Tab.noType;
        } else {
            typeChar.struct = currentType = typeCharObj.getType();
        }
    }

    /** A user-defined type name (only enum types reach here at B level). */
    @Override
    public void visit(Type_ident typeIdent) {
        Obj typeIdentObj = Tab.find(typeIdent.getI1());
        if (typeIdentObj == Tab.noObj) {
            report_error("Unknown type", typeIdent);
            typeIdent.struct = currentType = Tab.noType;
        } else if (typeIdentObj.getKind() != Obj.Type) {
            report_error("'" + typeIdent + "' is not a type", typeIdent);
            typeIdent.struct = currentType = Tab.noType;
        } else {
            typeIdent.struct = currentType = typeIdentObj.getType();
        }
    }

    // ---- variables ----

    /** A plain (non-array) variable in a `VarDecl`. */
    @Override
    public void visit(VarItem_var varItem_var) {
        if (currentType == null) currentType = Tab.noType;
        Obj var = Tab.currentScope().findSymbol(varItem_var.getI1());
        if (var == null || var == Tab.noObj) {
            var = Tab.insert(Obj.Var, varItem_var.getI1(), currentType);
        } else {
            report_error("Variable '" + varItem_var.getI1() + "' already exists", varItem_var);
        }
    }

    /** An array variable (`Type ident[]`) in a `VarDecl`. */
    @Override
    public void visit(VarItem_arr varItem_arr) {
        Obj var = Tab.currentScope().findSymbol(varItem_arr.getI1());
        if (var == null || var == Tab.noObj) {
            var = Tab.insert(Obj.Var, varItem_arr.getI1(), new Struct(Struct.Array, currentType));
        } else {
            report_error("Variable '" + varItem_arr.getI1() + "' already exists", varItem_arr);
        }
    }

    @Override
    public void visit(LocalType_int n) {
        currentType = Tab.intType;
    }

    @Override
    public void visit(LocalType_char n) {
        currentType = Tab.charType;
    }

    @Override
    public void visit(LocalType_bool n) {
        currentType = booleanType;
    }

    @Override
    public void visit(LocalVarDecl n) {
        if (currentType == null) currentType = Tab.noType;
    }

    // ---- methods ----

    /**
     * End of a method body: `main` must be void with no arguments, a
     * non-void method must have returned a value, then closes the method's scope.
     */
    @Override
    public void visit(MethodDecl methodDecl) {

        if (currentMethod != null && "main".equals(currentMethod.getName())) {
            if (currentMethod.getType() != Tab.noType) {
                report_error("Method 'main' must be declared void", methodDecl);
            }
            if (currentMethod.getLevel() != 0) {
                report_error("Method 'main' must take no arguments", methodDecl);
            }
        }
        if (currentMethod != null && currentMethod.getType() != Tab.noType && !returnHappened) {
            report_error("Method '" + currentMethod.getName() + "' must return a value", methodDecl);
        }

        if (currentMethod == null) {
            report_error("Internal error: currentMethod is null in MethodDecl", methodDecl);
            Tab.closeScope();
            return;
        }
        Tab.chainLocalSymbols(currentMethod);
        Tab.closeScope();

        currentMethod = null;
        returnHappened = false;
        returnWithValue = false;
    }

    /** `void ident(...)`: inserts the method and opens its scope. */
    @Override
    public void visit(MethRetAndName_void methRetAndName_void) {
        returnHappened = false;
        returnWithValue = false;
        currentMethod = Tab.insert(Obj.Meth, methRetAndName_void.getI1(), Tab.noType);
        methRetAndName_void.obj = currentMethod;
        Tab.openScope();
        if (methRetAndName_void.getI1().equalsIgnoreCase("main")) {
            mainMethod = currentMethod;
        }
    }

    /** `Type ident(...)`: inserts the method and opens its scope. */
    @Override
    public void visit(MethRetAndName_type methRetAndName_type) {
        returnHappened = false;
        returnWithValue = false;
        currentMethod = Tab.insert(Obj.Meth, methRetAndName_type.getI2(), currentType);
        methRetAndName_type.obj = currentMethod;
        Tab.openScope();
    }

    // ---- formal parameters ----

    /** A plain (non-array) formal parameter; its `fpPos` also becomes the
     *  method's arity (`Obj.Level`) so far. */
    @Override
    public void visit(FormPar_var formPar_var) {
        Obj var = null;

        if (currentMethod == null) {
            report_error("Internal error: no enclosing method", formPar_var);
        } else {
            var = Tab.currentScope().findSymbol(formPar_var.getI2());
        }
        if (var == null || var == Tab.noObj) {
            var = Tab.insert(Obj.Var, formPar_var.getI2(), currentType);
            int fp = currentMethod.getLevel() + 1;
            var.setFpPos(fp);
            currentMethod.setLevel(fp);
        } else {
            report_error("Formal parameter '" + formPar_var.getI2() + "' already exists", formPar_var);
        }
    }

    /** An array formal parameter, mirroring {@link #visit(FormPar_var)}. */
    @Override
    public void visit(FormPar_arr formPar_arr) {
        Obj var = null;

        if (currentMethod == null) {
            report_error("Internal error: no enclosing method", formPar_arr);
        } else {
            var = Tab.currentScope().findSymbol(formPar_arr.getI2());
        }
        if (var == null || var == Tab.noObj) {
            var = Tab.insert(Obj.Var, formPar_arr.getI2(), new Struct(Struct.Array, currentType));
            int fp = currentMethod.getLevel() + 1;
            var.setFpPos(fp);
            currentMethod.setLevel(fp);
        } else {
            report_error("Formal parameter '" + formPar_arr.getI2() + "' already exists", formPar_arr);
        }
    }

    // ---- enums ----

    /** `enum ident {` - inserts the enum as a type and opens a scope for its constants. */
    @Override
    public void visit(EnumName en) {
        currentEnumName = en.getI1();

        Obj exists = Tab.currentScope().findSymbol(currentEnumName);
        if (exists != null && exists != Tab.noObj) {
            report_error("Enum '" + currentEnumName + "' already exists", en);
            currentEnumName = null;
            currentEnumTypeObj = null;
            enumScopeOpened = false;
            return;
        }

        Struct enumStruct = new Struct(Struct.Enum);
        currentEnumTypeObj = Tab.insert(Obj.Type, currentEnumName, enumStruct);

        Tab.openScope();
        enumScopeOpened = true;

        enumNextValue = 0;
        enumAssignedValue = null;
        enumUsedValues.clear();
    }

    @Override
    public void visit(EnumAssignOpt_val opt) {
        enumAssignedValue = opt.getN1();
    }

    @Override
    public void visit(EnumAssignOpt_e opt) {
        enumAssignedValue = null;
    }

    /**
     * One `ident [= numConst]` inside an enum: assigns it the explicit value,
     * or the previous constant's value + 1 (0 if it's the first), enforcing
     * both name and value uniqueness within this enum.
     */
    @Override
    public void visit(EnumItem item) {
        if (!enumScopeOpened || currentEnumTypeObj == null) return;

        String constName = item.getI1();
        int val = (enumAssignedValue != null) ? enumAssignedValue : enumNextValue;

        Obj ex = Tab.currentScope().findSymbol(constName);
        if (ex != null && ex != Tab.noObj) {
            report_error("Enum constant '" + constName + "' already exists in '" + currentEnumName + "'", item);
            return;
        }

        if (enumUsedValues.contains(val)) {
            report_error("Value " + val + " already used in enum '" + currentEnumName + "'", item);
            return;
        }

        Obj con = Tab.insert(Obj.Con, constName, Tab.intType);
        con.setAdr(val);

        enumUsedValues.add(val);
        enumNextValue = val + 1;
        enumAssignedValue = null;
    }

    /** `}` closing an enum: chains its constants and closes its scope. */
    @Override
    public void visit(EnumDecl e) {
        if (enumScopeOpened) {
            if (currentEnumTypeObj != null) {
                Tab.chainLocalSymbols(currentEnumTypeObj);
            }
            Tab.closeScope();
        }

        enumScopeOpened = false;
        currentEnumTypeObj = null;
        currentEnumName = null;
        enumAssignedValue = null;
        enumNextValue = 0;
        enumUsedValues.clear();
    }

    // ---- factor ----

    @Override
    public void visit(Factor_num n) { n.struct = Tab.intType; }
    @Override
    public void visit(Factor_char n) { n.struct = Tab.charType; }
    @Override
    public void visit(Factor_bool n) { n.struct = booleanType; }

    /** A designator used as a factor: either a call (records the call's
     *  target for {@link #visit(CallEnd)}) or a plain value. */
    @Override
    public void visit(Factor_des f) {
        Obj o = f.getDesignator().obj;
        if (o == null || o == Tab.noObj) {
            f.struct = Tab.noType;
            return;
        }

        if (f.getFactorCallOpt() instanceof FactorCallOpt_call) {
            if (o.getKind() != Obj.Meth) {
                report_error("Only a method can be called", f);
                f.struct = Tab.noType;
            } else {
                if (!callStack.isEmpty()) callStack.peek().target = o;
                f.struct = o.getType();
            }
        } else {
            f.struct = o.getType();
        }
    }

    /**
     * End of a call's actual parameter list: validates argument count and
     * per-position assignment-compatibility against the target's formal
     * parameters (ordered by {@code fpPos}), after special-casing the
     * predeclared {@code chr}/{@code ord}/{@code len} procedures.
     */
    @Override
    public void visit(CallEnd ce) {
        if (callStack.isEmpty()) return;

        CallFrame fr = callStack.pop();
        Obj target = fr.target;
        ArrayList<Struct> args = fr.args;

        if (target == null || target == Tab.noObj) return;

        if (target.getKind() != Obj.Meth) {
            report_error("Call to a non-method designator: " + target.getName(), ce);
            return;
        }

        if (checkStandardCall(target, args, ce)) return;

        ArrayList<Obj> formals = new ArrayList<>();
        for (Obj s : target.getLocalSymbols()) {
            if (s.getFpPos() > 0) formals.add(s);
        }
        formals.sort((a, b) -> Integer.compare(a.getFpPos(), b.getFpPos()));

        int expected = target.getLevel();
        int got = (args == null) ? 0 : args.size();

        if (expected != got) {
            report_error("Wrong number of arguments in call to '" + target.getName() +
                    "' (expected " + expected + ", got " + got + ")", ce);
            return;
        }

        for (int i = 0; i < expected; i++) {
            Struct actual = args.get(i);
            Struct formal = formals.get(i).getType();

            if (actual == null || actual == Tab.noType) continue;

            if (!actual.assignableTo(formal)) {
                report_error("Argument #" + (i + 1) + " in call to '" + target.getName() +
                        "' is not compatible (expected " + typeToString(formal) +
                        ", got " + typeToString(actual) + ")", ce);
            }
        }
    }

    @Override
    public void visit(Factor_paren factorParen) {
        factorParen.struct = factorParen.getExpr().struct;
    }

    /** `new Type[Expr]` - only array creation is supported (no plain `new Type`). */
    @Override
    public void visit(Factor_new n) {
        Struct tNew = Tab.noType;
        Type tNode = n.getType();

        if (tNode instanceof Type_int) tNew = Tab.intType;
        else if (tNode instanceof Type_char) tNew = Tab.charType;
        else if (tNode instanceof Type_bool) tNew = booleanType;
        else if (tNode instanceof Type_ident) {
            Obj o = Tab.find(((Type_ident) tNode).getI1());
            if (o == Tab.noObj || o.getKind() != Obj.Type) {
                report_error("Unknown type in new: " + ((Type_ident) tNode).getI1(), n);
                n.struct = Tab.noType;
                return;
            }
            tNew = o.getType();
        }

        NewArrayOpt opt = n.getNewArrayOpt();

        if (opt instanceof NewArrayOpt_arr) {
            Struct idxT = ((NewArrayOpt_arr) opt).getExpr().struct;
            if (idxT != Tab.intType) {
                report_error("Array size in new must be int", n);
                n.struct = Tab.noType;
                return;
            }
            n.struct = new Struct(Struct.Array, tNew);
        } else {
            report_error("new Type (without []) is not supported in this language", n);
            n.struct = Tab.noType;
        }
    }

    // ---- designator statements ----

    /** `designator = expr;` - the destination must be a variable or array
     *  element, and the expression's type must be assignable to it. */
    @Override
    public void visit(DesignatorStatement_assign assign) {
        Obj dst = (assign.getDesignator() != null) ? assign.getDesignator().obj : null;
        Struct src = (assign.getExpr() != null) ? assign.getExpr().struct : null;

        if (dst == null || dst == Tab.noObj) return; // Designator's own visit already reported the error

        if (src == null) {
            report_error("Internal error: Expr has no computed type (struct == null)", assign);
            return;
        }
        if (src == Tab.noType) return; // already reported inside the expression

        int kind = dst.getKind();
        if (kind != Obj.Var && kind != Obj.Elem) {
            report_error("Assignment to an invalid variable " + dst.getName(), assign);
            return;
        }

        if (!src.assignableTo(dst.getType())) {
            report_error("Incompatible types in assignment to " + dst.getName()
                    + " (expected " + typeToString(dst.getType())
                    + ", got " + typeToString(src) + ")", assign);
        }
    }

    /** `designator++` - only valid on an int variable or array element. */
    @Override
    public void visit(DesignatorStatement_inc inc) {
        int kind = inc.getDesignator().obj.getKind();
        if (kind != Obj.Var && kind != Obj.Elem) {
            report_error("Increment of an invalid variable " + inc.getDesignator().obj.getName(), inc);
        } else if (!inc.getDesignator().obj.getType().equals(Tab.intType)) {
            report_error("Increment is only possible for type int: " + inc.getDesignator().obj.getName(), inc);
        }
    }

    /** `designator--`, mirroring {@link #visit(DesignatorStatement_inc)}. */
    @Override
    public void visit(DesignatorStatement_dec dec) {
        int kind = dec.getDesignator().obj.getKind();
        if (kind != Obj.Var && kind != Obj.Elem) {
            report_error("Decrement of an invalid variable " + dec.getDesignator().obj.getName(), dec);
        } else if (!dec.getDesignator().obj.getType().equals(Tab.intType)) {
            report_error("Decrement is only possible for type int: " + dec.getDesignator().obj.getName(), dec);
        }
    }

    /**
     * {@code dst = src.map(ident => expr);} Validates that: {@code src} is an
     * array of a built-in type; {@code ident} is an existing local/global
     * variable whose type matches {@code src}'s element type; {@code dst} is
     * an array whose element type is assignable from {@code expr}'s type.
     * On success, allocates a hidden loop-index local (needed by codegen to
     * drive the runtime loop) and stashes it, plus the resolved
     * {@code ident} variable, in {@link #mapLoopVars} / {@link #mapIdentVars}
     * for {@link CodeGenerator} to retrieve during its own pass.
     */
    @Override
    public void visit(DesignatorStatement_map n) {
        Obj dstArr = (n.getDesignator() != null) ? n.getDesignator().obj : null;
        Obj srcArr = (n.getDesignator1() != null) ? n.getDesignator1().obj : null;
        String identName = n.getI4();
        Struct exprType = (n.getExpr() != null) ? n.getExpr().struct : null;

        if (dstArr == null || dstArr == Tab.noObj) return;
        if (srcArr == null || srcArr == Tab.noObj) return;

        int dstKind = dstArr.getKind();
        if (dstKind != Obj.Var && dstKind != Obj.Elem) {
            report_error("map destination must be an array variable " + dstArr.getName(), n);
            return;
        }
        if (dstArr.getType().getKind() != Struct.Array) {
            report_error("map destination must be an array " + dstArr.getName(), n);
            return;
        }
        if (srcArr.getType().getKind() != Struct.Array) {
            report_error("map source must be an array " + srcArr.getName(), n);
            return;
        }

        Struct srcElemType = srcArr.getType().getElemType();
        Struct dstElemType = dstArr.getType().getElemType();

        if (srcElemType != Tab.intType && srcElemType != Tab.charType && srcElemType != booleanType) {
            report_error("map is only allowed over an array of a built-in type " + srcArr.getName(), n);
            return;
        }

        Obj identObj = Tab.find(identName);
        if (identObj == Tab.noObj) {
            report_error("Name '" + identName + "' is not declared", n);
            return;
        }
        if (identObj.getKind() != Obj.Var) {
            report_error("'" + identName + "' in map must be a variable", n);
            return;
        }
        if (!equiv(identObj.getType(), srcElemType)) {
            report_error("Type of variable '" + identName + "' does not match the element type of array "
                    + srcArr.getName(), n);
            return;
        }

        if (exprType == null) {
            report_error("Internal error: Expr has no computed type (struct == null) in map", n);
            return;
        }
        if (exprType == Tab.noType) return; // already reported inside the expression

        if (!exprType.assignableTo(dstElemType)) {
            report_error("Incompatible types in map assignment to " + dstArr.getName()
                    + " (expected " + typeToString(dstElemType)
                    + ", got " + typeToString(exprType) + ")", n);
            return;
        }

        if (currentMethod != null) {
            String hiddenName = "$map$" + (mapCounter++);
            Obj idx = Tab.insert(Obj.Var, hiddenName, Tab.intType);
            mapLoopVars.put(n, idx);
            mapIdentVars.put(n, identObj);
        }
    }

    // ---- designator ----

    /** A bare identifier: must already be declared, and be a variable,
     *  constant, method or type. */
    @Override
    public void visit(Designator_ident d) {
        Obj cur = Tab.find(d.getI1());
        if (cur == Tab.noObj) {
            report_error("Name '" + d.getI1() + "' is not declared", d);
            d.obj = Tab.noObj;
            return;
        }

        if (cur.getKind() != Obj.Var && cur.getKind() != Obj.Con &&
                cur.getKind() != Obj.Meth && cur.getKind() != Obj.Type) {
            report_error("Invalid use of name '" + d.getI1() + "'", d);
            d.obj = Tab.noObj;
            return;
        }

        d.obj = cur;
    }

    /** `designator[expr]`: the base must be an array and the index an int;
     *  resolves to a synthetic {@code Obj.Elem} of the array's element type. */
    @Override
    public void visit(Designator_index d) {
        Obj base = d.getDesignator().obj;

        if (base == null || base == Tab.noObj) {
            d.obj = Tab.noObj;
            return;
        }

        if (base.getType().getKind() != Struct.Array) {
            report_error("Indexing is only allowed on an array", d);
            d.obj = Tab.noObj;
            return;
        }

        Struct tIndex = d.getExpr().struct;
        if (tIndex == null || tIndex != Tab.intType) {
            report_error("Array index must be of type int", d);
            d.obj = Tab.noObj;
            return;
        }

        d.obj = new Obj(Obj.Elem, base.getName() + "[$]", base.getType().getElemType());
    }

    /** `designator.length`: the base must be an array; resolves to a
     *  synthetic int constant (its actual runtime value is computed by
     *  {@link CodeGenerator} via the {@code arraylength} opcode, not read
     *  from this placeholder). */
    @Override
    public void visit(Designator_length d) {
        Obj base = d.getDesignator().obj;

        if (base == null || base == Tab.noObj) {
            d.obj = Tab.noObj;
            return;
        }

        if (base.getType().getKind() != Struct.Array) {
            report_error("length is only allowed on an array", d);
            d.obj = Tab.noObj;
            return;
        }

        d.obj = new Obj(Obj.Con, base.getName() + ".length", Tab.intType);
        d.obj.setAdr(0);
    }

    /** `designator.ident`: only supported for enum constant access. */
    @Override
    public void visit(Designator_dot d) {
        Obj base = d.getDesignator().obj;

        if (base == null || base == Tab.noObj) {
            d.obj = Tab.noObj;
            return;
        }

        String name = d.getI2();

        if (base.getKind() != Obj.Type || base.getType().getKind() != Struct.Enum) {
            report_error("Dot access is only allowed on an enum type", d);
            d.obj = Tab.noObj;
            return;
        }

        Obj found = null;
        for (Obj o : base.getLocalSymbols()) {
            if (o.getName().equals(name)) {
                found = o;
                break;
            }
        }

        if (found == null) {
            report_error("Enum '" + base.getName() + "' has no constant '" + name + "'", d);
            d.obj = Tab.noObj;
            return;
        }

        d.obj = found;
    }

    /** `designator(...)` used as a whole statement: records the call's
     *  target for {@link #visit(CallEnd)}. */
    @Override
    public void visit(DesignatorStatement_call call) {
        Obj o = call.getDesignator().obj;
        if (o == null || o == Tab.noObj) return;

        if (o.getKind() != Obj.Meth) {
            report_error("Call to a non-method designator: " + o.getName(), call);
            return;
        }

        if (!callStack.isEmpty()) callStack.peek().target = o;
    }

    // ---- unary expr ----

    @Override
    public void visit(UnaryExpr_fact n) {
        n.struct = n.getFactor().struct;
    }

    @Override
    public void visit(UnaryExpr_minus n) {
        Struct t = n.getUnaryExpr().struct;
        if (t != Tab.intType) {
            report_error("Unary minus is only possible for type int", n);
            n.struct = Tab.noType;
        } else {
            n.struct = Tab.intType;
        }
    }

    @Override
    public void visit(UnaryExpr_not n) {
        Struct t = n.getUnaryExpr().struct;
        if (t != booleanType) {
            report_error("Operator '!' is only possible for type bool", n);
            n.struct = Tab.noType;
        } else {
            n.struct = booleanType;
        }
    }

    // ---- add expr ----

    @Override
    public void visit(AddExpr_one addExprOne) {
        addExprOne.struct = addExprOne.getMulExpr().struct;
    }

    @Override
    public void visit(AddExpr_plus addExprPlus) {
        Struct left = addExprPlus.getAddExpr().struct;
        Struct right = addExprPlus.getMulExpr().struct;
        if (left.equals(right)) {
            addExprPlus.struct = left;
        } else {
            report_error("Operator '+' is only possible for type int", addExprPlus);
            addExprPlus.struct = Tab.noType;
        }
    }

    @Override
    public void visit(AddExpr_minus addExprMinus) {
        Struct left = addExprMinus.getAddExpr().struct;
        Struct right = addExprMinus.getMulExpr().struct;
        if (left.equals(right)) {
            addExprMinus.struct = left;
        } else {
            report_error("Operator '-' is only possible for type int", addExprMinus);
            addExprMinus.struct = Tab.noType;
        }
    }

    // ---- mul expr ----

    @Override
    public void visit(MulExpr_one mulExprOne) {
        mulExprOne.struct = mulExprOne.getUnaryExpr().struct;
    }

    @Override
    public void visit(MulExpr_mul mulExprMul) {
        Struct left = mulExprMul.getMulExpr().struct;
        Struct right = mulExprMul.getUnaryExpr().struct;
        if (left.equals(right)) {
            mulExprMul.struct = Tab.intType;
        } else {
            report_error("Operator '*' is only possible for type int", mulExprMul);
            mulExprMul.struct = Tab.noType;
        }
    }

    @Override
    public void visit(MulExpr_div mulExprDiv) {
        Struct left = mulExprDiv.getMulExpr().struct;
        Struct right = mulExprDiv.getUnaryExpr().struct;
        if (left.equals(right)) {
            mulExprDiv.struct = Tab.intType;
        } else {
            report_error("Operator '/' is only possible for type int", mulExprDiv);
            mulExprDiv.struct = Tab.noType;
        }
    }

    @Override
    public void visit(MulExpr_mod mulExprMod) {
        Struct left = mulExprMod.getMulExpr().struct;
        Struct right = mulExprMod.getUnaryExpr().struct;
        if (left.equals(right)) {
            mulExprMod.struct = Tab.intType;
        } else {
            report_error("Operator '%' is only possible for type int", mulExprMod);
            mulExprMod.struct = Tab.noType;
        }
    }

    // ---- rel expr ----

    /** `AddExpr Relop AddExpr`: `==`/`!=` allow any compatible types
     *  (including arrays), the ordering operators require both operands to be int. */
    @Override
    public void visit(RelExpr_rel n) {
        Struct left = n.getAddExpr().struct;
        Struct right = n.getAddExpr1().struct;

        if (left == null || right == null || left == Tab.noType || right == Tab.noType) {
            n.struct = Tab.noType;
            return;
        }

        boolean isEq = (n.getRelop() instanceof Relop_eq) || (n.getRelop() instanceof Relop_neq);
        boolean isOrd = (n.getRelop() instanceof Relop_lt) ||
                (n.getRelop() instanceof Relop_leq) ||
                (n.getRelop() instanceof Relop_gt) ||
                (n.getRelop() instanceof Relop_geq);

        if (isEq) {
            if (!left.compatibleWith(right)) {
                report_error("Operator ==/!= requires compatible types", n);
                n.struct = Tab.noType;
                return;
            }
            n.struct = booleanType;
            return;
        }

        if (isOrd) {
            if (left != Tab.intType || right != Tab.intType) {
                report_error("Relational operators <,<=,>,>= are only allowed for int", n);
                n.struct = Tab.noType;
                return;
            }
            n.struct = booleanType;
            return;
        }

        report_error("Unknown relational operator", n);
        n.struct = Tab.noType;
    }

    /** A bare `AddExpr` used directly as a boolean value/condition (no relop). */
    @Override
    public void visit(RelExpr_add relExprAdd) {
        relExprAdd.struct = relExprAdd.getAddExpr().struct;
    }

    // ---- and expr ----

    @Override
    public void visit(AndExpr_rel andExprRel) {
        andExprRel.struct = andExprRel.getRelExpr().struct;
    }

    @Override
    public void visit(AndExpr_and n) {
        Struct left = n.getAndExpr().struct;
        Struct right = n.getRelExpr().struct;
        if (left == null || right == null || left == Tab.noType || right == Tab.noType) {
            n.struct = Tab.noType;
            return;
        }
        if (left != booleanType || right != booleanType) {
            report_error("Operator && is only possible for type boolean", n);
            n.struct = Tab.noType;
            return;
        }
        n.struct = booleanType;
    }

    // ---- or expr ----

    @Override
    public void visit(OrExpr_and orExprAnd) {
        orExprAnd.struct = orExprAnd.getAndExpr().struct;
    }

    @Override
    public void visit(OrExpr_or n) {
        Struct left = n.getOrExpr().struct;
        Struct right = n.getAndExpr().struct;
        if (left == null || right == null || left == Tab.noType || right == Tab.noType) {
            n.struct = Tab.noType;
            return;
        }
        if (left != booleanType || right != booleanType) {
            report_error("Operator || is only possible for type boolean", n);
            n.struct = Tab.noType;
            return;
        }
        n.struct = booleanType;
    }

    // ---- expr ----

    @Override
    public void visit(Expr_or exprOr) {
        exprOr.struct = exprOr.getOrExpr().struct;
    }

    /** `Condition ? Expr : Expr`: the condition must be boolean, and both
     *  branches must be of the same (equivalent) type. */
    @Override
    public void visit(Expr_ternary t) {
        Struct cond = t.getOrExpr().struct;
        Struct t1 = t.getExpr().struct;
        Struct t2 = t.getExpr1().struct;

        if (cond == null || t1 == null || t2 == null ||
                cond == Tab.noType || t1 == Tab.noType || t2 == Tab.noType) {
            t.struct = Tab.noType;
            return;
        }

        if (cond != booleanType) {
            report_error("Ternary operator condition must be boolean", t);
            t.struct = Tab.noType;
            return;
        }

        if (!equiv(t1, t2)) {
            report_error("The second and third operands of the ternary operator must be of the same type (got "
                    + typeToString(t1) + " and " + typeToString(t2) + ")", t);
            t.struct = Tab.noType;
            return;
        }

        t.struct = t1;
    }

    // ---- statements ----

    /** `read(designator)` - only valid for an int/char/boolean variable or array element. */
    @Override
    public void visit(Statement_read read) {
        int kind = read.getDesignator().obj.getKind();
        Struct t = read.getDesignator().obj.getType();
        if (kind != Obj.Var && kind != Obj.Elem) {
            report_error("Reading into an invalid variable " + read.getDesignator().obj.getName(), read);
        } else if (!t.equals(Tab.intType) && !t.equals(Tab.charType) && !t.equals(booleanType)) {
            report_error("Reading is only possible for types int, char and boolean: " + read.getDesignator().obj.getName(), read);
        }
    }

    @Override
    public void visit(Statement_print1 print1) {
        Struct t = print1.getExpr().struct;
        if (!t.equals(Tab.intType) && !t.equals(Tab.charType) && !t.equals(booleanType)) {
            report_error("Printing is only possible for types int, char and boolean", print1);
        }
    }

    @Override
    public void visit(Statement_print2 print2) {
        Struct t = print2.getExpr().struct;
        if (!t.equals(Tab.intType) && !t.equals(Tab.charType) && !t.equals(booleanType)) {
            report_error("Printing is only possible for types int, char and boolean", print2);
        }
    }

    /** `return;` - must be inside a method, and that method must be void. */
    @Override
    public void visit(Statement_return0 r) {
        if (currentMethod == null) {
            report_error("return is not allowed outside a method body", r);
            return;
        }

        returnHappened = true;

        if (currentMethod.getType() != Tab.noType) {
            report_error("return without an expression is not allowed (expected "
                    + typeToString(currentMethod.getType()) + ")", r);
        }
    }

    /** `return expr;` - must be inside a non-void method, and the expression's
     *  type must be equivalent to the method's return type. */
    @Override
    public void visit(Statement_return1 r) {
        if (currentMethod == null) {
            report_error("return is not allowed outside a method body", r);
            return;
        }

        returnHappened = true;

        if (currentMethod.getType() == Tab.noType) {
            report_error("return with an expression is not allowed in a void method", r);
            return;
        }

        Struct exprT = r.getExpr().struct;
        Struct methT = currentMethod.getType();

        if (exprT == null) {
            report_error("Internal error: return expression has no computed type", r);
            return;
        }
        if (exprT == Tab.noType) return; // already reported inside the expression

        if (!equiv(exprT, methT)) {
            report_error("Wrong return expression type (expected "
                    + typeToString(methT) + ", got " + typeToString(exprT) + ")", r);
        } else {
            returnWithValue = true;
        }
    }

    @Override
    public void visit(LoopStart n) {
        loopCnt++;
    }

    /** End of a `for` loop: its condition, if present, must be boolean. */
    @Override
    public void visit(Statement_for n) {
        loopCnt--;

        ForCondOpt opt = n.getForCondOpt();
        if (opt instanceof ForCondOpt_yes) {
            Struct condT = ((ForCondOpt_yes) opt).getOrExpr().struct;
            if (condT == null || condT == Tab.noType) return;
            if (condT != booleanType) {
                report_error("Condition in for statement must be of type boolean", n);
            }
        }
    }

    @Override
    public void visit(Statement_break n) {
        if (loopCnt == 0 && switchDepth == 0) {
            report_error("break is not allowed outside a loop or switch", n);
        }
    }

    @Override
    public void visit(Statement_continue n) {
        if (loopCnt == 0) {
            report_error("continue is not allowed outside a loop", n);
        }
    }

    @Override
    public void visit(SwitchStart n) {
        switchDepth++;
        caseLabels = new java.util.HashSet<>();
    }

    /** `switch(expr)`: the switch expression must be int, since case labels
     *  are integer constants. */
    @Override
    public void visit(Statement_switch n) {
        Struct t = n.getExpr().struct;
        if (t != null && t != Tab.noType && t != Tab.intType) {
            report_error("switch expression must be of type int", n);
        }

        switchDepth--;
        caseLabels = null;
    }

    /** `case numConst:` - case labels must be unique within the switch. */
    @Override
    public void visit(CaseBlock n) {
        if (caseLabels == null) return;
        int lab = n.getN1();
        if (!caseLabels.add(lab)) {
            report_error("Duplicate case label: " + lab, n);
        }
    }

    // ---- actual parameters ----

    /** Start of a call: pushes a fresh {@link CallFrame} to accumulate its
     *  target and argument types (the target itself is set in
     *  {@code Factor_des} or {@code DesignatorStatement_call}). */
    @Override
    public void visit(CallStart cs) {
        callStack.push(new CallFrame());
    }

    @Override
    public void visit(ActArg actArg) {
        if (callStack.isEmpty()) return;

        Struct t = actArg.getExpr().struct;
        if (t == null) t = Tab.noType;
        assert callStack.peek() != null;
        callStack.peek().args.add(t);
    }

    /** `if (Condition) ...` - the condition must be boolean. */
    @Override
    public void visit(Statement_if stmtIf) {
        Struct cond = stmtIf.getOrExpr().struct;
        if (cond == null || cond == Tab.noType) return;
        if (cond != booleanType) {
            report_error("Condition in if statement must be of type boolean", stmtIf);
        }
    }
}
