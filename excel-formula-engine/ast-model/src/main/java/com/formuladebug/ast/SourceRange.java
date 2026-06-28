package com.formuladebug.ast;

public class SourceRange {
    private final int start;
    private final int end;

    public SourceRange(int start, int end) {
        this.start = start;
        this.end = end;
    }

    public int getStart() { return start; }
    public int getEnd() { return end; }
    public int getLength() { return end - start; }

    @Override
    public String toString() {
        return "[" + start + "," + end + ")";
    }
}
