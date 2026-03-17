// generated with ast extension for cup
// version 0.8
// 17/2/2026 18:25:52


package rs.ac.bg.etf.pp1.ast;

public class Designator implements SyntaxNode {

    private SyntaxNode parent;
    private int line;
    public rs.etf.pp1.symboltable.concepts.Obj obj = null;

    private String I1;
    private DesSuffixList DesSuffixList;

    public Designator (String I1, DesSuffixList DesSuffixList) {
        this.I1=I1;
        this.DesSuffixList=DesSuffixList;
        if(DesSuffixList!=null) DesSuffixList.setParent(this);
    }

    public String getI1() {
        return I1;
    }

    public void setI1(String I1) {
        this.I1=I1;
    }

    public DesSuffixList getDesSuffixList() {
        return DesSuffixList;
    }

    public void setDesSuffixList(DesSuffixList DesSuffixList) {
        this.DesSuffixList=DesSuffixList;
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
        if(DesSuffixList!=null) DesSuffixList.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(DesSuffixList!=null) DesSuffixList.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(DesSuffixList!=null) DesSuffixList.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("Designator(\n");

        buffer.append(" "+tab+I1);
        buffer.append("\n");

        if(DesSuffixList!=null)
            buffer.append(DesSuffixList.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [Designator]");
        return buffer.toString();
    }
}
