// generated with ast extension for cup
// version 0.8
// 24/2/2026 17:33:41


package rs.ac.bg.etf.pp1.ast;

public class OrExpr_or extends OrExpr {

    private OrExpr OrExpr;
    private AndExpr AndExpr;

    public OrExpr_or (OrExpr OrExpr, AndExpr AndExpr) {
        this.OrExpr=OrExpr;
        if(OrExpr!=null) OrExpr.setParent(this);
        this.AndExpr=AndExpr;
        if(AndExpr!=null) AndExpr.setParent(this);
    }

    public OrExpr getOrExpr() {
        return OrExpr;
    }

    public void setOrExpr(OrExpr OrExpr) {
        this.OrExpr=OrExpr;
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
        if(OrExpr!=null) OrExpr.accept(visitor);
        if(AndExpr!=null) AndExpr.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(OrExpr!=null) OrExpr.traverseTopDown(visitor);
        if(AndExpr!=null) AndExpr.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(OrExpr!=null) OrExpr.traverseBottomUp(visitor);
        if(AndExpr!=null) AndExpr.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("OrExpr_or(\n");

        if(OrExpr!=null)
            buffer.append(OrExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(AndExpr!=null)
            buffer.append(AndExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [OrExpr_or]");
        return buffer.toString();
    }
}
