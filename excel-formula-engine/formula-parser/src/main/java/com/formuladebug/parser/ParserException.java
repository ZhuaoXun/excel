package com.formuladebug.parser;

public class ParserException extends RuntimeException {
    private final int position;
    private final String expected;
    private final String actual;

    public ParserException(String message, int position) {
        super(message);
        this.position = position;
        this.expected = null;
        this.actual = null;
    }

    public ParserException(String expected, String actual, int position) {
        super("Expected " + expected + " but got " + actual + " at position " + position);
        this.position = position;
        this.expected = expected;
        this.actual = actual;
    }

    public int getPosition() { return position; }
    public String getExpected() { return expected; }
    public String getActual() { return actual; }
}
