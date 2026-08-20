// generated with ast extension for cup
// version 0.8
// 20/7/2026 14:56:0


package rs.ac.bg.etf.pp1.ast;

public class AndExpr_and extends AndExpr {

    private AndExpr AndExpr;
    private AndJoin AndJoin;
    private RelExpr RelExpr;

    public AndExpr_and (AndExpr AndExpr, AndJoin AndJoin, RelExpr RelExpr) {
        this.AndExpr=AndExpr;
        if(AndExpr!=null) AndExpr.setParent(this);
        this.AndJoin=AndJoin;
        if(AndJoin!=null) AndJoin.setParent(this);
        this.RelExpr=RelExpr;
        if(RelExpr!=null) RelExpr.setParent(this);
    }

    public AndExpr getAndExpr() {
        return AndExpr;
    }

    public void setAndExpr(AndExpr AndExpr) {
        this.AndExpr=AndExpr;
    }

    public AndJoin getAndJoin() {
        return AndJoin;
    }

    public void setAndJoin(AndJoin AndJoin) {
        this.AndJoin=AndJoin;
    }

    public RelExpr getRelExpr() {
        return RelExpr;
    }

    public void setRelExpr(RelExpr RelExpr) {
        this.RelExpr=RelExpr;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(AndExpr!=null) AndExpr.accept(visitor);
        if(AndJoin!=null) AndJoin.accept(visitor);
        if(RelExpr!=null) RelExpr.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(AndExpr!=null) AndExpr.traverseTopDown(visitor);
        if(AndJoin!=null) AndJoin.traverseTopDown(visitor);
        if(RelExpr!=null) RelExpr.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(AndExpr!=null) AndExpr.traverseBottomUp(visitor);
        if(AndJoin!=null) AndJoin.traverseBottomUp(visitor);
        if(RelExpr!=null) RelExpr.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("AndExpr_and(\n");

        if(AndExpr!=null)
            buffer.append(AndExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(AndJoin!=null)
            buffer.append(AndJoin.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(RelExpr!=null)
            buffer.append(RelExpr.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [AndExpr_and]");
        return buffer.toString();
    }
}
