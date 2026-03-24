// generated with ast extension for cup
// version 0.8
// 24/2/2026 17:33:41


package rs.ac.bg.etf.pp1.ast;

public class Factor_new extends Factor {

    private Type Type;
    private NewArrayOpt NewArrayOpt;

    public Factor_new (Type Type, NewArrayOpt NewArrayOpt) {
        this.Type=Type;
        if(Type!=null) Type.setParent(this);
        this.NewArrayOpt=NewArrayOpt;
        if(NewArrayOpt!=null) NewArrayOpt.setParent(this);
    }

    public Type getType() {
        return Type;
    }

    public void setType(Type Type) {
        this.Type=Type;
    }

    public NewArrayOpt getNewArrayOpt() {
        return NewArrayOpt;
    }

    public void setNewArrayOpt(NewArrayOpt NewArrayOpt) {
        this.NewArrayOpt=NewArrayOpt;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(Type!=null) Type.accept(visitor);
        if(NewArrayOpt!=null) NewArrayOpt.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(Type!=null) Type.traverseTopDown(visitor);
        if(NewArrayOpt!=null) NewArrayOpt.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(Type!=null) Type.traverseBottomUp(visitor);
        if(NewArrayOpt!=null) NewArrayOpt.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("Factor_new(\n");

        if(Type!=null)
            buffer.append(Type.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(NewArrayOpt!=null)
            buffer.append(NewArrayOpt.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [Factor_new]");
        return buffer.toString();
    }
}
