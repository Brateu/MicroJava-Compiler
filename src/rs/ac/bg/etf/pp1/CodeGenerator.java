package rs.ac.bg.etf.pp1;

import rs.ac.bg.etf.pp1.ast.*;

import rs.etf.pp1.mj.runtime.Code;

public class CodeGenerator extends VisitorAdaptor {

    private int mainPC = 0;

    public int getMainPc() {
        return this.mainPC;
    }

    @Override
    public void visit(MethRetAndName methRetAndName){
        Code.put(Code.enter);
    }
}
