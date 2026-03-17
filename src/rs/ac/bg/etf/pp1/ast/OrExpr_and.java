// generated with ast extension for cup
// version 0.8
// 17/2/2026 18:25:52


package rs.ac.bg.etf.pp1.ast;

public class OrExpr_and extends OrExpr {

    private AndExpr AndExpr;

    public OrExpr_and (AndExpr AndExpr) {
        this.AndExpr=AndExpr;
        if(AndExpr!=null) AndExpr.setParent(this);
    }

    public AndExpr getAndExpr() {
        return AndExpr;
    }

    public void setAndExpr(AndExpr AndExpr) {
        this.AndExpr=AndExpr;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(AndExpr!=null) AndExpr.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(AndExpr!=null) AndExpr.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(AndExpr!=null) AndExpr.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("OrExpr_and(\n");

        if(AndExpr!=null)
            buffer.append(AndExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [OrExpr_and]");
        return buffer.toString();
    }
}
