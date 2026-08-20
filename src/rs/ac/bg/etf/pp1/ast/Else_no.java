// generated with ast extension for cup
// version 0.8
// 20/7/2026 14:56:0


package rs.ac.bg.etf.pp1.ast;

public class Else_no extends ElseOpt {

    private ElseNo ElseNo;

    public Else_no (ElseNo ElseNo) {
        this.ElseNo=ElseNo;
        if(ElseNo!=null) ElseNo.setParent(this);
    }

    public ElseNo getElseNo() {
        return ElseNo;
    }

    public void setElseNo(ElseNo ElseNo) {
        this.ElseNo=ElseNo;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(ElseNo!=null) ElseNo.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(ElseNo!=null) ElseNo.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(ElseNo!=null) ElseNo.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("Else_no(\n");

        if(ElseNo!=null)
            buffer.append(ElseNo.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [Else_no]");
        return buffer.toString();
    }
}
