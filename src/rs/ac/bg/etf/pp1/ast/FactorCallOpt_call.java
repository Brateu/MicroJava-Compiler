// generated with ast extension for cup
// version 0.8
// 24/2/2026 17:33:41


package rs.ac.bg.etf.pp1.ast;

public class FactorCallOpt_call extends FactorCallOpt {

    private CallStart CallStart;
    private ActParsOpt ActParsOpt;
    private CallEnd CallEnd;

    public FactorCallOpt_call (CallStart CallStart, ActParsOpt ActParsOpt, CallEnd CallEnd) {
        this.CallStart=CallStart;
        if(CallStart!=null) CallStart.setParent(this);
        this.ActParsOpt=ActParsOpt;
        if(ActParsOpt!=null) ActParsOpt.setParent(this);
        this.CallEnd=CallEnd;
        if(CallEnd!=null) CallEnd.setParent(this);
    }

    public CallStart getCallStart() {
        return CallStart;
    }

    public void setCallStart(CallStart CallStart) {
        this.CallStart=CallStart;
    }

    public ActParsOpt getActParsOpt() {
        return ActParsOpt;
    }

    public void setActParsOpt(ActParsOpt ActParsOpt) {
        this.ActParsOpt=ActParsOpt;
    }

    public CallEnd getCallEnd() {
        return CallEnd;
    }

    public void setCallEnd(CallEnd CallEnd) {
        this.CallEnd=CallEnd;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(CallStart!=null) CallStart.accept(visitor);
        if(ActParsOpt!=null) ActParsOpt.accept(visitor);
        if(CallEnd!=null) CallEnd.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(CallStart!=null) CallStart.traverseTopDown(visitor);
        if(ActParsOpt!=null) ActParsOpt.traverseTopDown(visitor);
        if(CallEnd!=null) CallEnd.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(CallStart!=null) CallStart.traverseBottomUp(visitor);
        if(ActParsOpt!=null) ActParsOpt.traverseBottomUp(visitor);
        if(CallEnd!=null) CallEnd.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("FactorCallOpt_call(\n");

        if(CallStart!=null)
            buffer.append(CallStart.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(ActParsOpt!=null)
            buffer.append(ActParsOpt.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(CallEnd!=null)
            buffer.append(CallEnd.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [FactorCallOpt_call]");
        return buffer.toString();
    }
}
