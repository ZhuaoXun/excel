package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.List;

public class ExternalRefNode extends AstNode {
    private final String workbookName;
    private final String sheetName;
    private final AstNode reference;
    private boolean resolved;
    private String unresolvedReason;

    public ExternalRefNode(String workbookName, String sheetName, AstNode reference) {
        this.workbookName = workbookName;
        this.sheetName = sheetName;
        this.reference = reference;
        this.resolved = false;
        this.unresolvedReason = null;
    }

    public String getWorkbookName() { return workbookName; }
    public String getSheetName() { return sheetName; }
    public AstNode getReference() { return reference; }

    public boolean isResolved() { return resolved; }
    public void setResolved(boolean resolved) { this.resolved = resolved; }

    public String getUnresolvedReason() { return unresolvedReason; }
    public void setUnresolvedReason(String reason) { this.unresolvedReason = reason; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitExternalRef(this); }

    @Override
    public List<AstNode> getChildren() { return List.of(reference); }

    @Override
    public String toFormulaString() {
        return "[" + workbookName + "]" + sheetName + "!" + reference.toFormulaString();
    }
}
