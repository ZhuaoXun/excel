package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.List;

public class UnaryOpNode extends AstNode {

    public enum UnaryOperator { NEGATE, PLUS, PERCENT }

    private final UnaryOperator operator;
    private final AstNode operand;

    public UnaryOpNode(UnaryOperator operator, AstNode operand) {
        this.operator = operator;
        this.operand = operand;
    }

    public UnaryOperator getOperator() { return operator; }
    public AstNode getOperand() { return operand; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitUnaryOp(this); }

    @Override
    public List<AstNode> getChildren() { return List.of(operand); }

    @Override
    public String toFormulaString() {
        return switch (operator) {
            case NEGATE -> "-" + operand.toFormulaString();
            case PLUS -> "+" + operand.toFormulaString();
            case PERCENT -> operand.toFormulaString() + "%";
        };
    }
}
