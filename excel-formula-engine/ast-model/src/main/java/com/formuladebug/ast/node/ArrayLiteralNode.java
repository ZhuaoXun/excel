package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ArrayLiteralNode extends AstNode {
    private final List<List<AstNode>> rows;

    public ArrayLiteralNode(List<List<AstNode>> rows) {
        this.rows = rows;
    }

    public List<List<AstNode>> getRows() { return rows; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitArrayLiteral(this); }

    @Override
    public List<AstNode> getChildren() {
        List<AstNode> all = new ArrayList<>();
        rows.forEach(all::addAll);
        return all;
    }

    @Override
    public String toFormulaString() {
        String content = rows.stream()
                .map(row -> row.stream()
                        .map(AstNode::toFormulaString)
                        .collect(Collectors.joining(",")))
                .collect(Collectors.joining(";"));
        return "{" + content + "}";
    }
}
