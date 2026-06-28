package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.List;
import java.util.stream.Collectors;

public class LambdaNode extends AstNode {
    private final List<String> parameters;
    private final AstNode body;

    public LambdaNode(List<String> parameters, AstNode body) {
        this.parameters = parameters;
        this.body = body;
    }

    public List<String> getParameters() { return parameters; }
    public AstNode getBody() { return body; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitLambda(this); }

    @Override
    public List<AstNode> getChildren() { return List.of(body); }

    @Override
    public String toFormulaString() {
        String params = parameters.stream().collect(Collectors.joining(","));
        return "LAMBDA(" + params + "," + body.toFormulaString() + ")";
    }
}
