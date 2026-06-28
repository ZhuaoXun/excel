package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.Collections;
import java.util.List;

public class LiteralNode extends AstNode {

    public enum LiteralType { NUMBER, STRING, BOOLEAN, ERROR }

    private final Object value;
    private final LiteralType literalType;

    public LiteralNode(double value) {
        this.value = value;
        this.literalType = LiteralType.NUMBER;
    }

    public LiteralNode(String value) {
        this.value = value;
        this.literalType = LiteralType.STRING;
    }

    public LiteralNode(boolean value) {
        this.value = value;
        this.literalType = LiteralType.BOOLEAN;
    }

    public LiteralNode(String errorValue, LiteralType type) {
        this.value = errorValue;
        this.literalType = type;
    }

    public Object getValue() { return value; }
    public LiteralType getLiteralType() { return literalType; }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitLiteral(this); }

    @Override
    public List<AstNode> getChildren() { return Collections.emptyList(); }

    @Override
    public String toFormulaString() {
        return switch (literalType) {
            case NUMBER -> {
                double d = (double) value;
                yield d == (long) d ? String.valueOf((long) d) : String.valueOf(d);
            }
            case STRING -> "\"" + value + "\"";
            case BOOLEAN -> ((Boolean) value) ? "TRUE" : "FALSE";
            case ERROR -> value.toString();
        };
    }
}
