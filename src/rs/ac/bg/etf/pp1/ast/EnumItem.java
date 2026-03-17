// generated with ast extension for cup
// version 0.8
// 17/2/2026 18:25:52


package rs.ac.bg.etf.pp1.ast;

public class EnumItem implements SyntaxNode {

    private SyntaxNode parent;
    private int line;
    private String I1;
    private EnumAssignOpt EnumAssignOpt;

    public EnumItem (String I1, EnumAssignOpt EnumAssignOpt) {
        this.I1=I1;
        this.EnumAssignOpt=EnumAssignOpt;
        if(EnumAssignOpt!=null) EnumAssignOpt.setParent(this);
    }

    public String getI1() {
        return I1;
    }

    public void setI1(String I1) {
        this.I1=I1;
    }

    public EnumAssignOpt getEnumAssignOpt() {
        return EnumAssignOpt;
    }

    public void setEnumAssignOpt(EnumAssignOpt EnumAssignOpt) {
        this.EnumAssignOpt=EnumAssignOpt;
    }

    public SyntaxNode getParent() {
        return parent;
    }

    public void setParent(SyntaxNode parent) {
        this.parent=parent;
    }

    public int getLine() {
        return line;
    }

    public void setLine(int line) {
        this.line=line;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(EnumAssignOpt!=null) EnumAssignOpt.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(EnumAssignOpt!=null) EnumAssignOpt.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(EnumAssignOpt!=null) EnumAssignOpt.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("EnumItem(\n");

        buffer.append(" "+tab+I1);
        buffer.append("\n");

        if(EnumAssignOpt!=null)
            buffer.append(EnumAssignOpt.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [EnumItem]");
        return buffer.toString();
    }
}
