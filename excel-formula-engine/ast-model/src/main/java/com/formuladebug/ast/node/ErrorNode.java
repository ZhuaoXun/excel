package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.Collections;
import java.util.List;

public class ErrorNode extends AstNode {
    private final String errorMessage;
    private final String partialContent;

    public ErrorNode(String errorMessage, String partialContent) {
        this.errorMessage = errorMessage;
        this.partialContent = partialContent;
    }

    public String getErrorMessage() { return errorMessage; }
    public String getPartialContent() { return partialContent; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitError(this); }

    @Override
    public List<AstNode> getChildren() { return Collections.emptyList(); }

    @Override
    public String toFormulaString() { return partialContent != null ? partialContent : "#ERROR"; }
}
