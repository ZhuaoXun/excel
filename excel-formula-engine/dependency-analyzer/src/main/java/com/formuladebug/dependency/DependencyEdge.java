package com.formuladebug.dependency;

public class DependencyEdge {
    private final CellAddress source;
    private final CellAddress target;
    private final boolean crossSheet;
    private final String referenceType;

    public DependencyEdge(CellAddress source, CellAddress target, boolean crossSheet, String referenceType) {
        this.source = source;
        this.target = target;
        this.crossSheet = crossSheet;
        this.referenceType = referenceType;
    }

    public CellAddress getSource() { return source; }
    public CellAddress getTarget() { return target; }
    public boolean isCrossSheet() { return crossSheet; }
    public String getReferenceType() { return referenceType; }

    @Override
    public String toString() {
        return source + " -> " + target + (crossSheet ? " [cross-sheet]" : "");
    }
}
