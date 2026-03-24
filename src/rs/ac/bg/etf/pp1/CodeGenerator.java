package rs.ac.bg.etf.pp1;

import rs.ac.bg.etf.pp1.ast.*;

import rs.etf.pp1.mj.runtime.Code;
import rs.etf.pp1.symboltable.Tab;
import rs.etf.pp1.symboltable.concepts.*;

public class CodeGenerator extends VisitorAdaptor {

    private int mainPC;

    public int getMainPc() {
        return this.mainPC;
    }

    public CodeGenerator() {
    }


    @Override
    public void visit(MethRetAndName_void node) {

        if ("main".equals(node.getI1())) {
            mainPC = Code.pc;
        }

        Code.put(Code.enter);
        Code.put(node.obj.getLevel());
        Code.put(node.obj.getLocalSymbols().size());
    }

    @Override
    public void visit(MethRetAndName_type node) {

        Code.put(Code.enter);
        Code.put(node.obj.getLevel());
        Code.put(node.obj.getLocalSymbols().size());
    }

    @Override
    public void visit(MethodDecl methodDecl){
        Code.put(Code.exit);
        Code.put(Code.return_);
    }

    @Override
    public void visit(Statement_print1 print1){
        Code.loadConst(0);
        if(print1.getExpr().struct == Tab.charType) {
            Code.put(Code.bprint);
        }
        else {
            Code.put(Code.print);
        }
    }

    @Override
    public void visit(Factor_num factor_num){
        Code.loadConst(factor_num.getN1());
    }

    @Override
    public void visit(Factor_char factor_char){
        Code.loadConst(factor_char.getC1());
    }

    @Override
    public void visit(Factor_bool factor_bool){
        Code.loadConst(factor_bool.getB1());
    }

    @Override
    public void visit(AddExpr_plus addExpr_plus){
        Code.put(Code.add);
    }

    @Override
    public void visit(AddExpr_minus addExpr_minus){
        Code.put(Code.sub);
    }

    @Override
    public void visit(MulExpr_mul mulExpr_mul){
        Code.put(Code.mul);
    }

    @Override
    public void visit(MulExpr_div mulExpr_div){
        Code.put(Code.div);

    }

    @Override
    public void visit(MulExpr_mod mulExpr_mod){
        Code.put(Code.rem);
    }

    @Override
    public void visit(Factor_des des){
        Code.load(des.getDesignator().obj);
    }

    @Override
    public void visit(Designator_ident d) {
        SyntaxNode parent = d.getParent();

        if (parent instanceof Designator_index) {
            Code.load(d.obj);
        }
    }

    @Override
    public void visit(DesignatorStatement_assign a) {
        Code.store(a.getDesignator().obj);
    }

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

    @Override
    public void visit(DesignatorStatement_inc inc) {
        Obj obj = inc.getDesignator().obj;

        if (obj.getKind() == Obj.Elem) {
            Code.put(Code.dup2);
            Code.load(obj);
            Code.loadConst(1);
            Code.put(Code.add);
            Code.store(obj);
        } else {
            Code.load(obj);
            Code.loadConst(1);
            Code.put(Code.add);
            Code.store(obj);
        }
    }

    @Override
    public void visit(DesignatorStatement_dec dec) {
        Obj obj = dec.getDesignator().obj;

        if (obj.getKind() == Obj.Elem) {
            Code.put(Code.dup2);
            Code.load(obj);
            Code.loadConst(1);
            Code.put(Code.sub);
            Code.store(obj);
        } else {
            Code.load(obj);
            Code.loadConst(1);
            Code.put(Code.sub);
            Code.store(obj);
        }
    }

    @Override
    public void visit(UnaryExpr_minus minus) {
        Code.put(Code.neg);
    }

    @Override
    public void visit(Factor_new new1) {
        Code.put(Code.newarray);
        if(new1.getType().struct.equals(Tab.intType)) {
            Code.put(1);
        }
        else {
            Code.put(0);
        }
    }

}
