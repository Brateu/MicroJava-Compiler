// generated with ast extension for cup
// version 0.8
// 17/2/2026 18:25:52


package rs.ac.bg.etf.pp1.ast;

public class Statement_switch extends Statement {

    private Expr Expr;
    private SwitchStart SwitchStart;
    private CaseBlocks CaseBlocks;

    public Statement_switch (Expr Expr, SwitchStart SwitchStart, CaseBlocks CaseBlocks) {
        this.Expr=Expr;
        if(Expr!=null) Expr.setParent(this);
        this.SwitchStart=SwitchStart;
        if(SwitchStart!=null) SwitchStart.setParent(this);
        this.CaseBlocks=CaseBlocks;
        if(CaseBlocks!=null) CaseBlocks.setParent(this);
    }

    public Expr getExpr() {
        return Expr;
    }

    public void setExpr(Expr Expr) {
        this.Expr=Expr;
    }

    public SwitchStart getSwitchStart() {
        return SwitchStart;
    }

    public void setSwitchStart(SwitchStart SwitchStart) {
        this.SwitchStart=SwitchStart;
    }

    public CaseBlocks getCaseBlocks() {
        return CaseBlocks;
    }

    public void setCaseBlocks(CaseBlocks CaseBlocks) {
        this.CaseBlocks=CaseBlocks;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(Expr!=null) Expr.accept(visitor);
        if(SwitchStart!=null) SwitchStart.accept(visitor);
        if(CaseBlocks!=null) CaseBlocks.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(Expr!=null) Expr.traverseTopDown(visitor);
        if(SwitchStart!=null) SwitchStart.traverseTopDown(visitor);
        if(CaseBlocks!=null) CaseBlocks.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(Expr!=null) Expr.traverseBottomUp(visitor);
        if(SwitchStart!=null) SwitchStart.traverseBottomUp(visitor);
        if(CaseBlocks!=null) CaseBlocks.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("Statement_switch(\n");

        if(Expr!=null)
            buffer.append(Expr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(SwitchStart!=null)
            buffer.append(SwitchStart.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(CaseBlocks!=null)
            buffer.append(CaseBlocks.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [Statement_switch]");
        return buffer.toString();
    }
}
