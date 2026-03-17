// generated with ast extension for cup
// version 0.8
// 17/2/2026 18:25:52


package rs.ac.bg.etf.pp1.ast;

public class Expr_or extends Expr {

    private OrExpr OrExpr;

    public Expr_or (OrExpr OrExpr) {
        this.OrExpr=OrExpr;
        if(OrExpr!=null) OrExpr.setParent(this);
    }

    public OrExpr getOrExpr() {
        return OrExpr;
    }

    public void setOrExpr(OrExpr OrExpr) {
        this.OrExpr=OrExpr;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(OrExpr!=null) OrExpr.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(OrExpr!=null) OrExpr.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(OrExpr!=null) OrExpr.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("Expr_or(\n");

        if(OrExpr!=null)
            buffer.append(OrExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [Expr_or]");
        return buffer.toString();
    }
}
