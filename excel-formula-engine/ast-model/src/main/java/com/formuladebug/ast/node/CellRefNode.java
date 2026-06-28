package com.formuladebug.ast.node;

import com.formuladebug.ast.visitor.AstVisitor;

import java.util.Collections;
import java.util.List;

public class CellRefNode extends AstNode {
    private final String column;
    private final int row;
    private final boolean colAbsolute;
    private final boolean rowAbsolute;

    public CellRefNode(String column, int row, boolean colAbsolute, boolean rowAbsolute) {
        this.column = column;
        this.row = row;
        this.colAbsolute = colAbsolute;
        this.rowAbsolute = rowAbsolute;
    }

    public String getColumn() { return column; }
    public int getRow() { return row; }
    public boolean isColAbsolute() { return colAbsolute; }
    public boolean isRowAbsolute() { return rowAbsolute; }

    public int getColumnIndex() {
        int index = 0;
        for (char c : column.toUpperCase().toCharArray()) {
            index = index * 26 + (c - 'A' + 1);
        }
        return index - 1;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) { return visitor.visitCellRef(this); }

    @Override
    public List<AstNode> getChildren() { return Collections.emptyList(); }

    @Override
    public String toFormulaString() {
        return (colAbsolute ? "$" : "") + column + (rowAbsolute ? "$" : "") + row;
    }
}
