package com.formuladebug.ast.node;

import com.formuladebug.ast.SourceRange;
import com.formuladebug.ast.visitor.AstVisitor;

import java.util.List;
import java.util.UUID;

public abstract class AstNode {
    private final String nodeId;
    private SourceRange sourceRange;

    protected AstNode() {
        this.nodeId = UUID.randomUUID().toString();
    }

    public String getNodeId() { return nodeId; }

    public SourceRange getSourceRange() { return sourceRange; }
    public void setSourceRange(SourceRange sourceRange) { this.sourceRange = sourceRange; }

    public abstract <T> T accept(AstVisitor<T> visitor);
    public abstract List<AstNode> getChildren();
    public abstract String toFormulaString();
}
