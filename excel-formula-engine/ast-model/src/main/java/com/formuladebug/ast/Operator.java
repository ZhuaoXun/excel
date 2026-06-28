package com.formuladebug.ast;

public enum Operator {
    PLUS("+"), MINUS("-"), MULTIPLY("*"), DIVIDE("/"), POWER("^"),
    CONCAT("&"), EQ("="), NE("<>"), LT("<"), GT(">"), LE("<="), GE(">="),
    PERCENT("%");

    private final String symbol;

    Operator(String symbol) { this.symbol = symbol; }
    public String getSymbol() { return symbol; }

    public static Operator fromSymbol(String s) {
        for (Operator op : values()) {
            if (op.symbol.equals(s)) return op;
        }
        throw new IllegalArgumentException("Unknown operator: " + s);
    }
}
