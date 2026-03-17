// generated with ast extension for cup
// version 0.8
// 17/2/2026 18:25:52


package rs.ac.bg.etf.pp1.ast;

public class DesSuffixList_rec extends DesSuffixList {

    private DesSuffixList DesSuffixList;
    private DesSuffix DesSuffix;

    public DesSuffixList_rec (DesSuffixList DesSuffixList, DesSuffix DesSuffix) {
        this.DesSuffixList=DesSuffixList;
        if(DesSuffixList!=null) DesSuffixList.setParent(this);
        this.DesSuffix=DesSuffix;
        if(DesSuffix!=null) DesSuffix.setParent(this);
    }

    public DesSuffixList getDesSuffixList() {
        return DesSuffixList;
    }

    public void setDesSuffixList(DesSuffixList DesSuffixList) {
        this.DesSuffixList=DesSuffixList;
    }

    public DesSuffix getDesSuffix() {
        return DesSuffix;
    }

    public void setDesSuffix(DesSuffix DesSuffix) {
        this.DesSuffix=DesSuffix;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(DesSuffixList!=null) DesSuffixList.accept(visitor);
        if(DesSuffix!=null) DesSuffix.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(DesSuffixList!=null) DesSuffixList.traverseTopDown(visitor);
        if(DesSuffix!=null) DesSuffix.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(DesSuffixList!=null) DesSuffixList.traverseBottomUp(visitor);
        if(DesSuffix!=null) DesSuffix.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("DesSuffixList_rec(\n");

        if(DesSuffixList!=null)
            buffer.append(DesSuffixList.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(DesSuffix!=null)
            buffer.append(DesSuffix.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [DesSuffixList_rec]");
        return buffer.toString();
    }
}
