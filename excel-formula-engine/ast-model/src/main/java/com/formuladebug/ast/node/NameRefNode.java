package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.Collections;
import java.util.List;

public class NameRefNode extends AstNode {
    private final String name;

    public NameRefNode(String name) {
        this.name = name;
    }

    public String getName() { return name; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitNameRef(this); }

    @Override
    public List<AstNode> getChildren() { return Collections.emptyList(); }

    @Override
    public String toFormulaString() { return name; }
}
