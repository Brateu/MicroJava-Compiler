// generated with ast extension for cup
// version 0.8
// 17/2/2026 18:25:52


package rs.ac.bg.etf.pp1.ast;

public class AddExpr_minus extends AddExpr {

    private AddExpr AddExpr;
    private MulExpr MulExpr;

    public AddExpr_minus (AddExpr AddExpr, MulExpr MulExpr) {
        this.AddExpr=AddExpr;
        if(AddExpr!=null) AddExpr.setParent(this);
        this.MulExpr=MulExpr;
        if(MulExpr!=null) MulExpr.setParent(this);
    }

    public AddExpr getAddExpr() {
        return AddExpr;
    }

    public void setAddExpr(AddExpr AddExpr) {
        this.AddExpr=AddExpr;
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
        if(AddExpr!=null) AddExpr.accept(visitor);
        if(MulExpr!=null) MulExpr.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(AddExpr!=null) AddExpr.traverseTopDown(visitor);
        if(MulExpr!=null) MulExpr.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(AddExpr!=null) AddExpr.traverseBottomUp(visitor);
        if(MulExpr!=null) MulExpr.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("AddExpr_minus(\n");

        if(AddExpr!=null)
            buffer.append(AddExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(MulExpr!=null)
            buffer.append(MulExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [AddExpr_minus]");
        return buffer.toString();
    }
}
