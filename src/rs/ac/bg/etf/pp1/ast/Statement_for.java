// generated with ast extension for cup
// version 0.8
// 20/7/2026 14:56:0


package rs.ac.bg.etf.pp1.ast;

public class Statement_for extends Statement {

    private ForInitOpt ForInitOpt;
    private ForCondStart ForCondStart;
    private ForCondOpt ForCondOpt;
    private ForStepMark ForStepMark;
    private ForStepOpt ForStepOpt;
    private LoopStart LoopStart;
    private Statement Statement;
    private ForAfterBody ForAfterBody;

    public Statement_for (ForInitOpt ForInitOpt, ForCondStart ForCondStart, ForCondOpt ForCondOpt, ForStepMark ForStepMark, ForStepOpt ForStepOpt, LoopStart LoopStart, Statement Statement, ForAfterBody ForAfterBody) {
        this.ForInitOpt=ForInitOpt;
        if(ForInitOpt!=null) ForInitOpt.setParent(this);
        this.ForCondStart=ForCondStart;
        if(ForCondStart!=null) ForCondStart.setParent(this);
        this.ForCondOpt=ForCondOpt;
        if(ForCondOpt!=null) ForCondOpt.setParent(this);
        this.ForStepMark=ForStepMark;
        if(ForStepMark!=null) ForStepMark.setParent(this);
        this.ForStepOpt=ForStepOpt;
        if(ForStepOpt!=null) ForStepOpt.setParent(this);
        this.LoopStart=LoopStart;
        if(LoopStart!=null) LoopStart.setParent(this);
        this.Statement=Statement;
        if(Statement!=null) Statement.setParent(this);
        this.ForAfterBody=ForAfterBody;
        if(ForAfterBody!=null) ForAfterBody.setParent(this);
    }

    public ForInitOpt getForInitOpt() {
        return ForInitOpt;
    }

    public void setForInitOpt(ForInitOpt ForInitOpt) {
        this.ForInitOpt=ForInitOpt;
    }

    public ForCondStart getForCondStart() {
        return ForCondStart;
    }

    public void setForCondStart(ForCondStart ForCondStart) {
        this.ForCondStart=ForCondStart;
    }

    public ForCondOpt getForCondOpt() {
        return ForCondOpt;
    }

    public void setForCondOpt(ForCondOpt ForCondOpt) {
        this.ForCondOpt=ForCondOpt;
    }

    public ForStepMark getForStepMark() {
        return ForStepMark;
    }

    public void setForStepMark(ForStepMark ForStepMark) {
        this.ForStepMark=ForStepMark;
    }

    public ForStepOpt getForStepOpt() {
        return ForStepOpt;
    }

    public void setForStepOpt(ForStepOpt ForStepOpt) {
        this.ForStepOpt=ForStepOpt;
    }

    public LoopStart getLoopStart() {
        return LoopStart;
    }

    public void setLoopStart(LoopStart LoopStart) {
        this.LoopStart=LoopStart;
    }

    public Statement getStatement() {
        return Statement;
    }

    public void setStatement(Statement Statement) {
        this.Statement=Statement;
    }

    public ForAfterBody getForAfterBody() {
        return ForAfterBody;
    }

    public void setForAfterBody(ForAfterBody ForAfterBody) {
        this.ForAfterBody=ForAfterBody;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(ForInitOpt!=null) ForInitOpt.accept(visitor);
        if(ForCondStart!=null) ForCondStart.accept(visitor);
        if(ForCondOpt!=null) ForCondOpt.accept(visitor);
        if(ForStepMark!=null) ForStepMark.accept(visitor);
        if(ForStepOpt!=null) ForStepOpt.accept(visitor);
        if(LoopStart!=null) LoopStart.accept(visitor);
        if(Statement!=null) Statement.accept(visitor);
        if(ForAfterBody!=null) ForAfterBody.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(ForInitOpt!=null) ForInitOpt.traverseTopDown(visitor);
        if(ForCondStart!=null) ForCondStart.traverseTopDown(visitor);
        if(ForCondOpt!=null) ForCondOpt.traverseTopDown(visitor);
        if(ForStepMark!=null) ForStepMark.traverseTopDown(visitor);
        if(ForStepOpt!=null) ForStepOpt.traverseTopDown(visitor);
        if(LoopStart!=null) LoopStart.traverseTopDown(visitor);
        if(Statement!=null) Statement.traverseTopDown(visitor);
        if(ForAfterBody!=null) ForAfterBody.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(ForInitOpt!=null) ForInitOpt.traverseBottomUp(visitor);
        if(ForCondStart!=null) ForCondStart.traverseBottomUp(visitor);
        if(ForCondOpt!=null) ForCondOpt.traverseBottomUp(visitor);
        if(ForStepMark!=null) ForStepMark.traverseBottomUp(visitor);
        if(ForStepOpt!=null) ForStepOpt.traverseBottomUp(visitor);
        if(LoopStart!=null) LoopStart.traverseBottomUp(visitor);
        if(Statement!=null) Statement.traverseBottomUp(visitor);
        if(ForAfterBody!=null) ForAfterBody.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("Statement_for(\n");

        if(ForInitOpt!=null)
            buffer.append(ForInitOpt.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(ForCondStart!=null)
            buffer.append(ForCondStart.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(ForCondOpt!=null)
            buffer.append(ForCondOpt.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(ForStepMark!=null)
            buffer.append(ForStepMark.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(ForStepOpt!=null)
            buffer.append(ForStepOpt.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(LoopStart!=null)
            buffer.append(LoopStart.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(Statement!=null)
            buffer.append(Statement.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(ForAfterBody!=null)
            buffer.append(ForAfterBody.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [Statement_for]");
        return buffer.toString();
    }
}
