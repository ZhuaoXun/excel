package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.List;

public class RangeNode extends AstNode {
    private final CellRefNode start;
    private final CellRefNode end;

    public RangeNode(CellRefNode start, CellRefNode end) {
        this.start = start;
        this.end = end;
    }

    public CellRefNode getStart() { return start; }
    public CellRefNode getEnd() { return end; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitRange(this); }

    @Override
    public List<AstNode> getChildren() { return List.of(start, end); }

    @Override
    public String toFormulaString() {
        return start.toFormulaString() + ":" + end.toFormulaString();
    }
}
