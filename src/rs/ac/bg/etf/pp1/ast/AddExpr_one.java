// generated with ast extension for cup
// version 0.8
// 17/2/2026 18:25:52


package rs.ac.bg.etf.pp1.ast;

public class AddExpr_one extends AddExpr {

    private MulExpr MulExpr;

    public AddExpr_one (MulExpr MulExpr) {
        this.MulExpr=MulExpr;
        if(MulExpr!=null) MulExpr.setParent(this);
    }

    public MulExpr getMulExpr() {
        return MulExpr;
    }

    public void setMulExpr(MulExpr MulExpr) {
        this.MulExpr=MulExpr;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(MulExpr!=null) MulExpr.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(MulExpr!=null) MulExpr.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(MulExpr!=null) MulExpr.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("AddExpr_one(\n");

        if(MulExpr!=null)
            buffer.append(MulExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [AddExpr_one]");
        return buffer.toString();
    }
}
