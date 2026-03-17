// generated with ast extension for cup
// version 0.8
// 17/2/2026 18:25:52


package rs.ac.bg.etf.pp1.ast;

public class ConstInitMore_comma extends ConstInitMore {

    private String I1;
    private Constant Constant;
    private ConstInitMore ConstInitMore;

    public ConstInitMore_comma (String I1, Constant Constant, ConstInitMore ConstInitMore) {
        this.I1=I1;
        this.Constant=Constant;
        if(Constant!=null) Constant.setParent(this);
        this.ConstInitMore=ConstInitMore;
        if(ConstInitMore!=null) ConstInitMore.setParent(this);
    }

    public String getI1() {
        return I1;
    }

    public void setI1(String I1) {
        this.I1=I1;
    }

    public Constant getConstant() {
        return Constant;
    }

    public void setConstant(Constant Constant) {
        this.Constant=Constant;
    }

    public ConstInitMore getConstInitMore() {
        return ConstInitMore;
    }

    public void setConstInitMore(ConstInitMore ConstInitMore) {
        this.ConstInitMore=ConstInitMore;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(Constant!=null) Constant.accept(visitor);
        if(ConstInitMore!=null) ConstInitMore.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(Constant!=null) Constant.traverseTopDown(visitor);
        if(ConstInitMore!=null) ConstInitMore.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(Constant!=null) Constant.traverseBottomUp(visitor);
        if(ConstInitMore!=null) ConstInitMore.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("ConstInitMore_comma(\n");

        buffer.append(" "+tab+I1);
        buffer.append("\n");

        if(Constant!=null)
            buffer.append(Constant.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(ConstInitMore!=null)
            buffer.append(ConstInitMore.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [ConstInitMore_comma]");
        return buffer.toString();
    }
}
