package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class LetNode extends AstNode {
    private final List<Map.Entry<String, AstNode>> bindings;
    private final AstNode body;

    public LetNode(List<Map.Entry<String, AstNode>> bindings, AstNode body) {
        this.bindings = bindings;
        this.body = body;
    }

    public static Map.Entry<String, AstNode> binding(String name, AstNode expr) {
        return new AbstractMap.SimpleImmutableEntry<>(name, expr);
    }

    public List<Map.Entry<String, AstNode>> getBindings() { return bindings; }
    public AstNode getBody() { return body; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitLet(this); }

    @Override
    public List<AstNode> getChildren() {
        List<AstNode> children = new ArrayList<>();
        for (var entry : bindings) {
            children.add(entry.getValue());
        }
        children.add(body);
        return children;
    }

    @Override
    public String toFormulaString() {
        String bindingStr = bindings.stream()
                .map(e -> e.getKey() + "," + e.getValue().toFormulaString())
                .collect(Collectors.joining(","));
        return "LET(" + bindingStr + "," + body.toFormulaString() + ")";
    }
}
