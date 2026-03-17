// generated with ast extension for cup
// version 0.8
// 17/2/2026 18:25:52


package rs.ac.bg.etf.pp1.ast;

public class DesSuffix_length extends DesSuffix {

    public DesSuffix_length () {
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("DesSuffix_length(\n");

        buffer.append(tab);
        buffer.append(") [DesSuffix_length]");
        return buffer.toString();
    }
}
