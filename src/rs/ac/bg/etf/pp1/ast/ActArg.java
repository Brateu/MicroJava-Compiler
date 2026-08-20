// generated with ast extension for cup
// version 0.8
// 20/7/2026 14:56:0


package rs.ac.bg.etf.pp1.ast;

public class ActArg implements SyntaxNode {

    private SyntaxNode parent;
    private int line;
    private ArithCtxStart ArithCtxStart;
    private Expr Expr;

    public ActArg (ArithCtxStart ArithCtxStart, Expr Expr) {
        this.ArithCtxStart=ArithCtxStart;
        if(ArithCtxStart!=null) ArithCtxStart.setParent(this);
        this.Expr=Expr;
        if(Expr!=null) Expr.setParent(this);
    }

    public ArithCtxStart getArithCtxStart() {
        return ArithCtxStart;
    }

    public void setArithCtxStart(ArithCtxStart ArithCtxStart) {
        this.ArithCtxStart=ArithCtxStart;
    }

    public Expr getExpr() {
        return Expr;
    }

    public void setExpr(Expr Expr) {
        this.Expr=Expr;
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
        if(ArithCtxStart!=null) ArithCtxStart.accept(visitor);
        if(Expr!=null) Expr.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(ArithCtxStart!=null) ArithCtxStart.traverseTopDown(visitor);
        if(Expr!=null) Expr.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(ArithCtxStart!=null) ArithCtxStart.traverseBottomUp(visitor);
        if(Expr!=null) Expr.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("ActArg(\n");

        if(ArithCtxStart!=null)
            buffer.append(ArithCtxStart.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(Expr!=null)
            buffer.append(Expr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [ActArg]");
        return buffer.toString();
    }
}
