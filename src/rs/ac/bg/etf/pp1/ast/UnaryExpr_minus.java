// generated with ast extension for cup
// version 0.8
// 24/2/2026 17:33:41


package rs.ac.bg.etf.pp1.ast;

public class UnaryExpr_minus extends UnaryExpr {

    private UnaryExpr UnaryExpr;

    public UnaryExpr_minus (UnaryExpr UnaryExpr) {
        this.UnaryExpr=UnaryExpr;
        if(UnaryExpr!=null) UnaryExpr.setParent(this);
    }

    public UnaryExpr getUnaryExpr() {
        return UnaryExpr;
    }

    public void setUnaryExpr(UnaryExpr UnaryExpr) {
        this.UnaryExpr=UnaryExpr;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(UnaryExpr!=null) UnaryExpr.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(UnaryExpr!=null) UnaryExpr.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(UnaryExpr!=null) UnaryExpr.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("UnaryExpr_minus(\n");

        if(UnaryExpr!=null)
            buffer.append(UnaryExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [UnaryExpr_minus]");
        return buffer.toString();
    }
}
