package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.List;

public class SheetRefNode extends AstNode {
    private final String sheetName;
    private final AstNode reference;

    public SheetRefNode(String sheetName, AstNode reference) {
        this.sheetName = sheetName;
        this.reference = reference;
    }

    public String getSheetName() { return sheetName; }
    public AstNode getReference() { return reference; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitSheetRef(this); }

    @Override
    public List<AstNode> getChildren() { return List.of(reference); }

    @Override
    public String toFormulaString() {
        boolean needsQuote = sheetName.contains(" ") || sheetName.contains("'");
        String prefix = needsQuote ? "'" + sheetName + "'" : sheetName;
        return prefix + "!" + reference.toFormulaString();
    }
}
