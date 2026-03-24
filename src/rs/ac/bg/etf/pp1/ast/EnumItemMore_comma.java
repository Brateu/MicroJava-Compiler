// generated with ast extension for cup
// version 0.8
// 24/2/2026 17:33:41


package rs.ac.bg.etf.pp1.ast;

public class EnumItemMore_comma extends EnumItemMore {

    private EnumItem EnumItem;
    private EnumItemMore EnumItemMore;

    public EnumItemMore_comma (EnumItem EnumItem, EnumItemMore EnumItemMore) {
        this.EnumItem=EnumItem;
        if(EnumItem!=null) EnumItem.setParent(this);
        this.EnumItemMore=EnumItemMore;
        if(EnumItemMore!=null) EnumItemMore.setParent(this);
    }

    public EnumItem getEnumItem() {
        return EnumItem;
    }

    public void setEnumItem(EnumItem EnumItem) {
        this.EnumItem=EnumItem;
    }

    public EnumItemMore getEnumItemMore() {
        return EnumItemMore;
    }

    public void setEnumItemMore(EnumItemMore EnumItemMore) {
        this.EnumItemMore=EnumItemMore;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(EnumItem!=null) EnumItem.accept(visitor);
        if(EnumItemMore!=null) EnumItemMore.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(EnumItem!=null) EnumItem.traverseTopDown(visitor);
        if(EnumItemMore!=null) EnumItemMore.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(EnumItem!=null) EnumItem.traverseBottomUp(visitor);
        if(EnumItemMore!=null) EnumItemMore.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("EnumItemMore_comma(\n");

        if(EnumItem!=null)
            buffer.append(EnumItem.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(EnumItemMore!=null)
            buffer.append(EnumItemMore.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [EnumItemMore_comma]");
        return buffer.toString();
    }
}
