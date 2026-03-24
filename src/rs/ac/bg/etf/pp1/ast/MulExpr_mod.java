// generated with ast extension for cup
// version 0.8
// 24/2/2026 17:33:41


package rs.ac.bg.etf.pp1.ast;

public class MulExpr_mod extends MulExpr {

    private MulExpr MulExpr;
    private UnaryExpr UnaryExpr;

    public MulExpr_mod (MulExpr MulExpr, UnaryExpr UnaryExpr) {
        this.MulExpr=MulExpr;
        if(MulExpr!=null) MulExpr.setParent(this);
        this.UnaryExpr=UnaryExpr;
        if(UnaryExpr!=null) UnaryExpr.setParent(this);
    }

    public MulExpr getMulExpr() {
        return MulExpr;
    }

    public void setMulExpr(MulExpr MulExpr) {
        this.MulExpr=MulExpr;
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
        if(MulExpr!=null) MulExpr.accept(visitor);
        if(UnaryExpr!=null) UnaryExpr.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(MulExpr!=null) MulExpr.traverseTopDown(visitor);
        if(UnaryExpr!=null) UnaryExpr.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(MulExpr!=null) MulExpr.traverseBottomUp(visitor);
        if(UnaryExpr!=null) UnaryExpr.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("MulExpr_mod(\n");

        if(MulExpr!=null)
            buffer.append(MulExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(UnaryExpr!=null)
            buffer.append(UnaryExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [MulExpr_mod]");
        return buffer.toString();
    }
}
