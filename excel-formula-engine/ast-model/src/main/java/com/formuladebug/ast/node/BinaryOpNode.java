package com.formuladebug.ast.node;

import com.formuladebug.ast.Operator;
import com.formuladebug.ast.visitor.AstVisitor;

import java.util.List;

public class BinaryOpNode extends AstNode {
    private final AstNode left;
    private final Operator operator;
    private final AstNode right;

    public BinaryOpNode(AstNode left, Operator operator, AstNode right) {
        this.left = left;
        this.operator = operator;
        this.right = right;
    }

    public AstNode getLeft() { return left; }
    public Operator getOperator() { return operator; }
    public AstNode getRight() { return right; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitBinaryOp(this); }

    @Override
    public List<AstNode> getChildren() { return List.of(left, right); }

    @Override
    public String toFormulaString() {
        return left.toFormulaString() + operator.getSymbol() + right.toFormulaString();
    }
}
