package rs.ac.bg.etf.pp1;

import rs.ac.bg.etf.pp1.ast.*;
import rs.etf.pp1.mj.runtime.Code;
import rs.etf.pp1.symboltable.Tab;
import rs.etf.pp1.symboltable.concepts.Obj;
import rs.etf.pp1.symboltable.concepts.Struct;

import java.util.*;

/**
 * Generates MJ VM bytecode by visiting the AST produced by the parser, after
 * {@link SemAnalyzer} has already validated it. Boolean conditions, loops and
 * the ternary operator are all implemented with backpatched jump addresses:
 * an instruction referencing a not-yet-known target is emitted with a
 * placeholder address, whose position is recorded and later resolved with
 * {@link Code#fixup(int)} once the real target address is known.
 */
public class CodeGenerator extends VisitorAdaptor {

    private int mainPC;

    /** Entry point address of {@code main()}, needed for the object file header. */
    public int getMainPc() {
        return this.mainPC;
    }

    public CodeGenerator() {
    }

    // ---- if / boolean short-circuit state ----

    /** Per boolean sub-expression: addresses of forward jumps taken when it is true. */
    private final Stack<List<Integer>> jumpIfTrue = new Stack<>();
    /** Per boolean sub-expression: addresses of forward jumps taken when it is false. */
    private final Stack<List<Integer>> jumpIfFalse = new Stack<>();
    /** Address of the jump-over-else placeholder, one per enclosing if-statement. */
    private final Stack<Integer> afterThen = new Stack<>();

    /** Left operand's false-list, held while the right operand of {@code &&} is generated. */
    private final Stack<List<Integer>> leftAndFalse = new Stack<>();
    /** Left operand's true-list, held while the right operand of {@code ||} is generated. */
    private final Stack<List<Integer>> leftOrTrue = new Stack<>();

    /** >0 while generating code for a boolean condition (if/for/ternary), where a
     *  relational/bare expression contributes jump-lists instead of a materialized 0/1 value. */
    private int inCondition = 0;
    private int pendingNotCount = 0;
    /** Marks parenthesized sub-conditions already converted to jump-lists, so a
     *  wrapping {@code !} or combinator knows to reuse them rather than re-emit. */
    private final Map<SyntaxNode, Boolean> readyConditionNode = new IdentityHashMap<>();

    /** Saved {@link #inCondition} values for `Expr` used in a non-boolean role
     *  (array index, call argument, {@code new T[Expr]} size) that can sit
     *  lexically inside a condition's Expr subtree. Without this, inCondition
     *  leaks in and RelExpr_add would wrongly treat e.g. an array index as its
     *  own nested boolean condition. Pushed by {@link #visit(ArithCtxStart)},
     *  popped by whichever production embeds the protected Expr. */
    private final Stack<Integer> arithCtxStack = new Stack<>();

    /** Ternary: OrExpr materializes a plain 0/1 value (the inCondition==0 branch
     *  of RelExpr_*), then TernaryThen/TernaryElse branch on it directly. */
    private final Stack<Integer> ternaryFalseFixup = new Stack<>();
    private final Stack<Integer> ternaryEndFixup = new Stack<>();

    /** Patches every address in {@code list} to point at the current code position. */
    private void fixupList(List<Integer> list) {
        for (int addr : list) {
            Code.fixup(addr);
        }
    }

    private List<Integer> merge(List<Integer> a, List<Integer> b) {
        List<Integer> res = new ArrayList<>(a);
        res.addAll(b);
        return res;
    }

    /** Unwraps a trivial {@code AddExpr} (no operators) down to its inner
     *  UnaryExpr, or null if it isn't trivial - used to detect an already-
     *  processed parenthesized condition. */
    private UnaryExpr extractUnaryExpr(AddExpr addExpr) {
        if (!(addExpr instanceof AddExpr_one)) return null;
        MulExpr mulExpr = ((AddExpr_one) addExpr).getMulExpr();
        if (!(mulExpr instanceof MulExpr_one)) return null;
        return ((MulExpr_one) mulExpr).getUnaryExpr();
    }

    private int getRelOp(Relop relop) {
        if (relop instanceof Relop_eq)  return Code.eq;
        if (relop instanceof Relop_neq) return Code.ne;
        if (relop instanceof Relop_lt)  return Code.lt;
        if (relop instanceof Relop_gt)  return Code.gt;
        if (relop instanceof Relop_leq) return Code.le;
        if (relop instanceof Relop_geq) return Code.ge;
        throw new RuntimeException("Unknown relop");
    }

    // ---- for loop state ----

    /** Jump-back target (start of the loop condition), one per enclosing for. */
    private final Stack<Integer> forCondPc = new Stack<>();
    /** False-list of the loop condition, fixed up at loop exit. */
    private final Stack<List<Integer>> forExitFalse = new Stack<>();
    private final Stack<List<Integer>> breakJumpStack = new Stack<>();
    private final Stack<List<Integer>> continueJumpStack = new Stack<>();

    /** Holds the for-loop's step AST node so it can be replayed after the loop
     *  body, since MJ's step syntactically appears before the body but must
     *  execute after it. */
    private final Stack<ForStepOpt> deferredForStep = new Stack<>();
    /** True while the step subtree is being walked in its natural syntactic
     *  position, so its codegen can be suppressed there and re-emitted later. */
    private boolean captureForStep = false;
    private boolean emitDeferredStep = false;

    /** True while codegen should stay silent because it is either the for-step's
     *  first (syntactic-position) pass, or the map statement's transform
     *  expression before its real per-iteration replay. */
    private boolean suppressStepCodegen() {
        return (captureForStep && !emitDeferredStep) || captureMapExpr;
    }

    // ---- map statement state ----

    /** True while the map statement's transform Expr is being walked in its
     *  natural syntactic position; codegen is suppressed until it is replayed
     *  for real inside the hand-built loop in {@link #visit(DesignatorStatement_map)}. */
    private boolean captureMapExpr = false;

    // ---- methods ----

    /** Method prologue for a void method: records the method's entry PC (and
     *  main's, if this is main), then emits `enter psize, lsize`. */
    @Override
    public void visit(MethRetAndName_void node) {
        node.obj.setAdr(Code.pc);

        if ("main".equals(node.getI1())) {
            mainPC = Code.pc;
        }

        Code.put(Code.enter);
        Code.put(node.obj.getLevel());
        Code.put(node.obj.getLocalSymbols().size());
    }

    /** Method prologue for a non-void method: same as {@link #visit(MethRetAndName_void)}. */
    @Override
    public void visit(MethRetAndName_type node) {
        node.obj.setAdr(Code.pc);

        Code.put(Code.enter);
        Code.put(node.obj.getLevel());
        Code.put(node.obj.getLocalSymbols().size());
    }

    /** Method epilogue: `exit; return`, always emitted even if an explicit
     *  `return` already ran (matches the VM's expected method tail shape). */
    @Override
    public void visit(MethodDecl methodDecl) {
        Code.put(Code.exit);
        Code.put(Code.return_);
    }

    // ---- statements ----

    /** `print(expr)` with the default field width of 0. */
    @Override
    public void visit(Statement_print1 print1) {
        Code.loadConst(0);
        if (print1.getExpr().struct == Tab.charType) {
            Code.put(Code.bprint);
        } else {
            Code.put(Code.print);
        }
    }

    /** `print(expr, width)` with an explicit field width. */
    @Override
    public void visit(Statement_print2 print2) {
        Code.loadConst(print2.getN2());
        if (print2.getExpr().struct == Tab.charType) {
            Code.put(Code.bprint);
        } else {
            Code.put(Code.print);
        }
    }

    /** `read(designator)`: reads a word or byte depending on the target's type,
     *  then stores it into the designator. */
    @Override
    public void visit(Statement_read r) {
        Struct t = r.getDesignator().obj.getType();

        if (t == Tab.charType) {
            Code.put(Code.bread);
        } else {
            Code.put(Code.read);
        }

        Code.store(r.getDesignator().obj);
    }

    /** `return;` in a void method. */
    @Override
    public void visit(Statement_return0 return0) {
        Code.put(Code.exit);
        Code.put(Code.return_);
    }

    /** `return expr;` - the value is already on the stack from Expr's own codegen. */
    @Override
    public void visit(Statement_return1 return1) {
        Code.put(Code.exit);
        Code.put(Code.return_);
    }

    // ---- factors / expressions ----

    @Override
    public void visit(Factor_num factor_num) {
        if (suppressStepCodegen()) return;
        Code.loadConst(factor_num.getN1());
    }

    @Override
    public void visit(Factor_char factor_char) {
        if (suppressStepCodegen()) return;
        Code.loadConst(factor_char.getC1());
    }

    @Override
    public void visit(Factor_bool factor_bool) {
        if (suppressStepCodegen()) return;
        Code.loadConst(factor_bool.getB1());
    }

    /** A designator used as a value: loads it, unless it is actually a call
     *  (handled by {@link #visit(FactorCallOpt_call)}, whose return value is
     *  already the result) or a `.length` access (handled by
     *  {@link #visit(Designator_length)} via `arraylength`). */
    @Override
    public void visit(Factor_des des) {
        if (suppressStepCodegen()) return;

        Obj obj = des.getDesignator().obj;

        if (des.getFactorCallOpt() instanceof FactorCallOpt_call) {
            return;
        }

        if (des.getDesignator() instanceof Designator_length) {
            return;
        }

        Code.load(obj);
    }

    /** Emits the call for a designator used as a value-producing factor
     *  (e.g. `x = f(a, b);`). Actual arguments are already on the stack from
     *  their own codegen, pushed in declaration order. */
    @Override
    public void visit(FactorCallOpt_call call) {
        if (suppressStepCodegen()) return;

        Obj target = ((Factor_des) call.getParent()).getDesignator().obj;
        emitCall(target);
    }

    /**
     * Emits a call to {@code target}, special-casing the predeclared
     * {@code chr}/{@code ord}/{@code len} standard procedures: they have no
     * real method body or PC (only a symbol table entry from {@code Tab.init()}),
     * so calling them like an ordinary method would jump to a bogus address.
     * Shared by {@link #visit(FactorCallOpt_call)} (value context) and
     * {@link #visit(DesignatorStatement_call)} (statement context, which pops
     * the result afterward).
     */
    private void emitCall(Obj target) {
        String name = target.getName();

        if ("chr".equals(name) || "ord".equals(name)) {
            // int and char share the same word representation on this VM, so
            // the single argument's value already on the stack doubles as
            // the return value - no instruction needed.
            return;
        }
        if ("len".equals(name)) {
            Code.put(Code.arraylength);
            return;
        }

        int offset = target.getAdr() - Code.pc;
        Code.put(Code.call);
        Code.put2(offset);
    }

    /** Restores {@link #inCondition} saved by {@link #visit(ArithCtxStart)} once
     *  a call argument's Expr has been fully generated. */
    @Override
    public void visit(ActArg a) {
        inCondition = arithCtxStack.pop();
    }

    /** `new Type[Expr]`: the size is already on the stack from Expr's own
     *  codegen; emits `newarray` sized for a byte array (char elements) or a
     *  word array (everything else). */
    @Override
    public void visit(Factor_new new1) {
        if (suppressStepCodegen()) return;

        Code.put(Code.newarray);
        Struct elemType = new1.getType().struct;
        if (elemType == Tab.charType) {
            Code.put(0);
        } else {
            Code.put(1);
        }
    }

    /** Restores {@link #inCondition} saved by {@link #visit(ArithCtxStart)} once
     *  a `new Type[Expr]` size expression has been fully generated. */
    @Override
    public void visit(NewArrayOpt_arr n) {
        inCondition = arithCtxStack.pop();
    }

    @Override
    public void visit(AddExpr_plus addExpr_plus) {
        if (suppressStepCodegen()) return;
        Code.put(Code.add);
    }

    @Override
    public void visit(AddExpr_minus addExpr_minus) {
        if (suppressStepCodegen()) return;
        Code.put(Code.sub);
    }

    @Override
    public void visit(MulExpr_mul mulExpr_mul) {
        if (suppressStepCodegen()) return;
        Code.put(Code.mul);
    }

    @Override
    public void visit(MulExpr_div mulExpr_div) {
        if (suppressStepCodegen()) return;
        Code.put(Code.div);
    }

    @Override
    public void visit(MulExpr_mod mulExpr_mod) {
        if (suppressStepCodegen()) return;
        Code.put(Code.rem);
    }

    @Override
    public void visit(UnaryExpr_minus minus) {
        if (suppressStepCodegen()) return;
        Code.put(Code.neg);
    }

    // ---- designators / calls / assignment ----

    /** A bare identifier: only needs to load its own value when it is the base
     *  of an indexing (`Designator_index`) or length (`Designator_length`)
     *  expression - the array reference must be on the stack before the index
     *  or `arraylength` opcode follows. In every other role, whatever consumes
     *  this designator (assignment, read, a value context, ...) calls
     *  {@code Code.load}/{@code Code.store} on its resolved {@code Obj} itself. */
    @Override
    public void visit(Designator_ident d) {
        if (suppressStepCodegen()) return;

        SyntaxNode parent = d.getParent();
        if (parent instanceof Designator_index || parent instanceof Designator_length) {
            Code.load(d.obj);
        }
    }

    /** `designator.length`: the base array reference is already on the stack
     *  (pushed by {@link #visit(Designator_ident)}'s parent check). */
    @Override
    public void visit(Designator_length d) {
        if (suppressStepCodegen()) return;
        Code.put(Code.arraylength);
    }

    /** Restores {@link #inCondition} saved by {@link #visit(ArithCtxStart)} once
     *  an array index Expr has been fully generated. No bytecode is emitted
     *  here: the base reference and index are already on the stack in the
     *  right order for whichever {@code Code.load}/{@code Code.store} call
     *  consumes this designator's {@code Obj.Elem}. */
    @Override
    public void visit(Designator_index d) {
        inCondition = arithCtxStack.pop();
    }

    /** `designator = expr;` - the value is already on the stack. */
    @Override
    public void visit(DesignatorStatement_assign a) {
        if (suppressStepCodegen()) return;
        Code.store(a.getDesignator().obj);
    }

    /** A call used as a whole statement (its result, if any, is discarded). */
    @Override
    public void visit(DesignatorStatement_call call) {
        if (suppressStepCodegen()) return;

        Obj target = call.getDesignator().obj;
        emitCall(target);

        if (target.getType() != Tab.noType) {
            Code.put(Code.pop);
        }
    }

    /** `designator++`. Array elements need a `dup2` first, since the load
     *  that follows consumes the base+index pair that the store will need again. */
    @Override
    public void visit(DesignatorStatement_inc inc) {
        if (suppressStepCodegen()) return;

        Obj obj = inc.getDesignator().obj;

        if (obj.getKind() == Obj.Elem) {
            Code.put(Code.dup2);
        }

        Code.load(obj);
        Code.loadConst(1);
        Code.put(Code.add);
        Code.store(obj);
    }

    /** `designator--`, mirroring {@link #visit(DesignatorStatement_inc)}. */
    @Override
    public void visit(DesignatorStatement_dec dec) {
        if (suppressStepCodegen()) return;

        Obj obj = dec.getDesignator().obj;

        if (obj.getKind() == Obj.Elem) {
            Code.put(Code.dup2);
        }

        Code.load(obj);
        Code.loadConst(1);
        Code.put(Code.sub);
        Code.store(obj);
    }

    /** Marks the start of the map statement's transform expression, so its
     *  natural-position codegen is suppressed until replayed for real, once
     *  per iteration, inside {@link #visit(DesignatorStatement_map)}. */
    @Override
    public void visit(MapExprStart node) {
        captureMapExpr = true;
    }

    /**
     * {@code dst = src.map(ident => expr);} Desugars to a hand-emitted loop
     * equivalent to:
     * <pre>
     * dst = new ElemType[src.length]
     * idx = 0
     * while (idx < src.length) {
     *     ident = src[idx]
     *     dst[idx] = expr   // expr replayed here, once per iteration
     *     idx++
     * }
     * </pre>
     * {@code dst} is allocated here (same length as {@code src}) since the
     * spec only requires it be declared beforehand, not already allocated.
     * The loop index is a hidden local variable created by
     * {@link SemAnalyzer#visit(DesignatorStatement_map)} during the semantic
     * pass (so it is already counted in this method's `enter` local count);
     * it and the resolved {@code ident} variable are looked up here via
     * {@link SemAnalyzer#mapLoopVars} / {@link SemAnalyzer#mapIdentVars}
     * since {@code DesignatorStatement} nodes carry no {@code .obj} field of
     * their own to stash them on directly.
     */
    @Override
    public void visit(DesignatorStatement_map n) {
        captureMapExpr = false;

        // If this whole statement is itself sitting in a for-loop's init/step
        // clause, defer entirely to that mechanism (mirrors every other
        // DesignatorStatement variant's suppressStepCodegen() check).
        if (captureForStep && !emitDeferredStep) return;

        Obj srcArr = n.getDesignator1().obj;
        Obj dstArr = n.getDesignator().obj;
        Obj idxObj = SemAnalyzer.mapLoopVars.get(n);
        Obj identObj = SemAnalyzer.mapIdentVars.get(n);
        Expr expr = n.getExpr();

        if (srcArr == null || dstArr == null || idxObj == null || identObj == null || expr == null) {
            return; // semantic analysis already rejected this node
        }

        boolean srcByte = srcArr.getType().getElemType() == Tab.charType;
        boolean dstByte = dstArr.getType().getElemType() == Tab.charType;

        // dst = new <elemType>[src.length]
        Code.load(srcArr);
        Code.put(Code.arraylength);
        Code.put(Code.newarray);
        Code.put(dstByte ? 0 : 1);
        Code.store(dstArr);

        // idx = 0
        Code.loadConst(0);
        Code.store(idxObj);

        int condPc = Code.pc;

        // if (!(idx < src.length)) goto exit
        Code.load(idxObj);
        Code.load(srcArr);
        Code.put(Code.arraylength);
        Code.putFalseJump(Code.lt, 0);
        int exitFixup = Code.pc - 2;

        // ident = src[idx]
        Code.load(srcArr);
        Code.load(idxObj);
        Code.put(srcByte ? Code.baload : Code.aload);
        Code.store(identObj);

        // dst[idx] = <expr, replayed with ident bound to src[idx]>
        Code.load(dstArr);
        Code.load(idxObj);
        expr.traverseBottomUp(this);
        Code.put(dstByte ? Code.bastore : Code.astore);

        // idx++
        Code.load(idxObj);
        Code.loadConst(1);
        Code.put(Code.add);
        Code.store(idxObj);

        Code.putJump(condPc);

        Code.fixup(exitFixup);
    }

    // ---- relational expressions / boolean flow ----

    /**
     * A real comparison ({@code AddExpr Relop AddExpr}). Outside a condition
     * context (e.g. {@code x = (a == b);}) it materializes an actual 0/1
     * value on the stack. Inside a condition context it instead contributes a
     * true-list and a false-list of forward-jump addresses, composed by the
     * enclosing {@code &&}/{@code ||}/{@code if} machinery.
     */
    @Override
    public void visit(RelExpr_rel node) {
        if (suppressStepCodegen()) return;

        if (inCondition == 0) {
            int op = getRelOp(node.getRelop());

            Code.putFalseJump(op, 0);
            int falseAddr = Code.pc - 2;

            Code.loadConst(1);
            Code.putJump(0);
            int endAddr = Code.pc - 2;

            Code.fixup(falseAddr);
            Code.loadConst(0);

            Code.fixup(endAddr);
            return;
        }

        List<Integer> t = new ArrayList<>();
        List<Integer> f = new ArrayList<>();

        int op = getRelOp(node.getRelop());

        Code.putFalseJump(op, 0);
        f.add(Code.pc - 2);

        Code.putJump(0);
        t.add(Code.pc - 2);

        jumpIfTrue.push(t);
        jumpIfFalse.push(f);
    }

    /**
     * A bare {@code AddExpr} with no relop, used directly as a boolean value
     * (e.g. a bool variable as an `if` condition). Outside a condition
     * context this is a no-op: the AddExpr's own value is already on the
     * stack and needs no conversion. Inside a condition context it
     * synthesizes a `!= 0` test and contributes true/false jump-lists, same
     * as {@link #visit(RelExpr_rel)}.
     */
    @Override
    public void visit(RelExpr_add node) {
        if (suppressStepCodegen()) return;

        if (inCondition == 0) {
            return;
        }

        UnaryExpr u = extractUnaryExpr(node.getAddExpr());

        if (u != null && readyConditionNode.containsKey(u)) {
            return;
        }

        List<Integer> t = new ArrayList<>();
        List<Integer> f = new ArrayList<>();

        Code.loadConst(0);

        Code.putFalseJump(Code.ne, 0);
        f.add(Code.pc - 2);

        Code.putJump(0);
        t.add(Code.pc - 2);

        if ((pendingNotCount % 2) == 1) {
            List<Integer> tmp = t;
            t = f;
            f = tmp;
        }
        pendingNotCount = 0;

        jumpIfTrue.push(t);
        jumpIfFalse.push(f);
    }

    // ---- ternary operator ----

    /** Right after the ternary's {@code ?}: the condition's OrExpr just
     *  materialized a plain 0/1 value (since inCondition is 0 there); jumps
     *  to the else-branch if it is 0. */
    @Override
    public void visit(TernaryThen node) {
        if (suppressStepCodegen()) return;

        Code.loadConst(0);
        Code.putFalseJump(Code.ne, 0);
        ternaryFalseFixup.push(Code.pc - 2);
    }

    /** Right after the then-branch, before the {@code :}: jumps over the
     *  else-branch, and marks the else-branch's start as the false-jump target. */
    @Override
    public void visit(TernaryElse node) {
        if (suppressStepCodegen()) return;

        Code.putJump(0);
        ternaryEndFixup.push(Code.pc - 2);
        Code.fixup(ternaryFalseFixup.pop());
    }

    /** After both branches: resolves the jump-over-else target. */
    @Override
    public void visit(Expr_ternary node) {
        if (suppressStepCodegen()) return;
        Code.fixup(ternaryEndFixup.pop());
    }

    // ---- if / else ----

    @Override
    public void visit(IfStart node) {
        inCondition++;
    }

    /** Saves {@link #inCondition} and resets it to 0 before generating an
     *  `Expr` used in a non-boolean role (array index, call argument,
     *  `new T[Expr]` size) that may sit lexically inside a condition. */
    @Override
    public void visit(ArithCtxStart node) {
        arithCtxStack.push(inCondition);
        inCondition = 0;
    }

    @Override
    public void visit(AndJoin node) {
        List<Integer> leftTrue = jumpIfTrue.pop();
        List<Integer> leftFalse = jumpIfFalse.pop();

        fixupList(leftTrue);
        leftAndFalse.push(leftFalse);
    }

    @Override
    public void visit(AndExpr_and node) {
        List<Integer> rightTrue = jumpIfTrue.pop();
        List<Integer> rightFalse = jumpIfFalse.pop();

        List<Integer> leftFalse = leftAndFalse.pop();

        jumpIfTrue.push(rightTrue);
        jumpIfFalse.push(merge(leftFalse, rightFalse));
    }

    @Override
    public void visit(OrJoin node) {
        List<Integer> leftTrue = jumpIfTrue.pop();
        List<Integer> leftFalse = jumpIfFalse.pop();

        fixupList(leftFalse);
        leftOrTrue.push(leftTrue);
    }

    @Override
    public void visit(OrExpr_or node) {
        List<Integer> rightTrue = jumpIfTrue.pop();
        List<Integer> rightFalse = jumpIfFalse.pop();

        List<Integer> leftTrue = leftOrTrue.pop();

        jumpIfTrue.push(merge(leftTrue, rightTrue));
        jumpIfFalse.push(rightFalse);
    }

    /** End of the if's condition: resolves the true-list to fall into the
     *  then-branch, keeps the false-list for {@code else}/{@code ElseNo}. */
    @Override
    public void visit(IfCond node) {
        List<Integer> t = jumpIfTrue.pop();
        List<Integer> f = jumpIfFalse.pop();

        fixupList(t);
        jumpIfFalse.push(f);

        pendingNotCount = 0;
        inCondition--;
    }

    /** Start of an else-branch: jumps over it from the end of the then-branch,
     *  and resolves the condition's false-list to land here. */
    @Override
    public void visit(ElseStart node) {
        Code.putJump(0);
        afterThen.push(Code.pc - 2);

        List<Integer> f = jumpIfFalse.pop();
        fixupList(f);
    }

    /** No else-branch: the condition's false-list just falls through to here. */
    @Override
    public void visit(ElseNo node) {
        List<Integer> f = jumpIfFalse.pop();
        fixupList(f);
    }

    /** Resolves the jump-over-else target, if there was an else-branch. */
    @Override
    public void visit(Statement_if node) {
        if (node.getElseOpt() instanceof Else_yes) {
            Code.fixup(afterThen.pop());
        }
    }

    // ---- logical not ----

    /**
     * {@code !expr}. Outside a condition context it materializes a 0/1 value.
     * Inside a condition context, if the operand is a parenthesized
     * sub-condition already converted to jump-lists, it simply swaps the
     * true/false lists; otherwise it increments a pending-not counter that
     * {@link #visit(RelExpr_add)} consults to invert its own jump-lists once
     * the operand is actually processed.
     */
    @Override
    public void visit(UnaryExpr_not node) {
        if (suppressStepCodegen()) return;

        if (inCondition == 0) {
            Code.loadConst(0);
            Code.putFalseJump(Code.eq, 0);
            int falseAdr = Code.pc - 2;

            Code.loadConst(1);
            Code.putJump(0);
            int endAdr = Code.pc - 2;

            Code.fixup(falseAdr);
            Code.loadConst(0);

            Code.fixup(endAdr);
            return;
        }

        if (readyConditionNode.containsKey(node.getUnaryExpr())) {
            List<Integer> t = jumpIfTrue.pop();
            List<Integer> f = jumpIfFalse.pop();

            jumpIfTrue.push(f);
            jumpIfFalse.push(t);

            readyConditionNode.put(node, true);
            return;
        }

        pendingNotCount++;
    }

    /** Marks a parenthesized factor inside a condition context as a
     *  ready-made sub-condition, for {@link #visit(UnaryExpr_not)} to detect. */
    @Override
    public void visit(UnaryExpr_fact node) {
        if (suppressStepCodegen()) return;

        if (inCondition > 0 && node.getFactor() instanceof Factor_paren) {
            readyConditionNode.put(node, true);
        }
    }

    // ---- for loop ----

    /** Records the loop-condition's jump-back target and enters a condition context. */
    @Override
    public void visit(ForCondStart node) {
        forCondPc.push(Code.pc);
        inCondition++;
    }

    /** Empty for-condition (`for(...;;...)`): synthesizes an always-true jump-list. */
    @Override
    public void visit(ForCondOpt_no node) {
        List<Integer> t = new ArrayList<>();
        List<Integer> f = new ArrayList<>();

        Code.putJump(0);
        t.add(Code.pc - 2);

        jumpIfTrue.push(t);
        jumpIfFalse.push(f);
    }

    /** Marks the start of the step clause's syntactic position, so its codegen
     *  is captured (suppressed) rather than emitted here. */
    @Override
    public void visit(ForStepMark node) {
        captureForStep = true;
    }

    @Override
    public void visit(ForStepOpt_yes node) {
        if (captureForStep) {
            deferredForStep.push(node);
            captureForStep = false;
        }
    }

    @Override
    public void visit(ForStepOpt_no node) {
        if (captureForStep) {
            deferredForStep.push(node);
            captureForStep = false;
        }
    }

    /** Start of the loop body: resolves the condition's true-list to fall
     *  into it, and opens fresh break/continue jump lists for this loop. */
    @Override
    public void visit(LoopStart node) {
        List<Integer> t = jumpIfTrue.pop();
        List<Integer> f = jumpIfFalse.pop();

        fixupList(t);
        forExitFalse.push(f);

        breakJumpStack.push(new ArrayList<>());
        continueJumpStack.push(new ArrayList<>());

        inCondition--;
    }

    @Override
    public void visit(Statement_break node) {
        Code.putJump(0);
        breakJumpStack.peek().add(Code.pc - 2);
    }

    @Override
    public void visit(Statement_continue node) {
        Code.putJump(0);
        continueJumpStack.peek().add(Code.pc - 2);
    }

    /**
     * End of the loop body: resolves pending {@code continue} jumps to land
     * here, replays the deferred step expression for real (its natural-position
     * pass earlier was suppressed), jumps back to re-check the condition, then
     * resolves the loop-exit false-list and pending {@code break} jumps.
     */
    @Override
    public void visit(ForAfterBody node) {
        fixupList(continueJumpStack.pop());

        ForStepOpt stepOpt = deferredForStep.pop();
        if (stepOpt instanceof ForStepOpt_yes) {
            emitDeferredStep = true;
            captureForStep = false;
            stepOpt.traverseBottomUp(this);
            emitDeferredStep = false;
        }

        Code.putJump(forCondPc.pop());

        fixupList(forExitFalse.pop());
        fixupList(breakJumpStack.pop());
    }
}
