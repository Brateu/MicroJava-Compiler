// generated with ast extension for cup
// version 0.8
// 17/2/2026 18:25:52


package rs.ac.bg.etf.pp1.ast;

public class CaseBlocks_rec extends CaseBlocks {

    private CaseBlocks CaseBlocks;
    private CaseBlock CaseBlock;

    public CaseBlocks_rec (CaseBlocks CaseBlocks, CaseBlock CaseBlock) {
        this.CaseBlocks=CaseBlocks;
        if(CaseBlocks!=null) CaseBlocks.setParent(this);
        this.CaseBlock=CaseBlock;
        if(CaseBlock!=null) CaseBlock.setParent(this);
    }

    public CaseBlocks getCaseBlocks() {
        return CaseBlocks;
    }

    public void setCaseBlocks(CaseBlocks CaseBlocks) {
        this.CaseBlocks=CaseBlocks;
    }

    public CaseBlock getCaseBlock() {
        return CaseBlock;
    }

    public void setCaseBlock(CaseBlock CaseBlock) {
        this.CaseBlock=CaseBlock;
    }

    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    public void childrenAccept(Visitor visitor) {
        if(CaseBlocks!=null) CaseBlocks.accept(visitor);
        if(CaseBlock!=null) CaseBlock.accept(visitor);
    }

    public void traverseTopDown(Visitor visitor) {
        accept(visitor);
        if(CaseBlocks!=null) CaseBlocks.traverseTopDown(visitor);
        if(CaseBlock!=null) CaseBlock.traverseTopDown(visitor);
    }

    public void traverseBottomUp(Visitor visitor) {
        if(CaseBlocks!=null) CaseBlocks.traverseBottomUp(visitor);
        if(CaseBlock!=null) CaseBlock.traverseBottomUp(visitor);
        accept(visitor);
    }

    public String toString(String tab) {
        StringBuffer buffer=new StringBuffer();
        buffer.append(tab);
        buffer.append("CaseBlocks_rec(\n");

        if(CaseBlocks!=null)
            buffer.append(CaseBlocks.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        if(CaseBlock!=null)
            buffer.append(CaseBlock.toString("  "+tab));
        else
            buffer.append(tab+"  null");
        buffer.append("\n");

        buffer.append(tab);
        buffer.append(") [CaseBlocks_rec]");
        return buffer.toString();
    }
}
