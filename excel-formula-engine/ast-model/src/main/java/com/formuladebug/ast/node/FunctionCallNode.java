package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class FunctionCallNode extends AstNode {
    private final String functionName;
    private final List<AstNode> arguments;

    public FunctionCallNode(String functionName, List<AstNode> arguments) {
        this.functionName = functionName;
        this.arguments = new ArrayList<>(arguments);
    }

    public String getFunctionName() { return functionName; }
    public List<AstNode> getArguments() { return arguments; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitFunctionCall(this); }

    @Override
    public List<AstNode> getChildren() { return arguments; }

    @Override
    public String toFormulaString() {
        String args = arguments.stream()
                .map(AstNode::toFormulaString)
                .collect(Collectors.joining(","));
        return functionName + "(" + args + ")";
    }
}
