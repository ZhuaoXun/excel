package com.formuladebug.dependency;

import java.util.Objects;

public class CellAddress {
    private final String sheetName;
    private final String column;
    private final int row;

    public CellAddress(String sheetName, String column, int row) {
        this.sheetName = sheetName;
        this.column = column.toUpperCase();
        this.row = row;
    }

    public static CellAddress external(String workbookName, String sheetName, String refString) {
        String qualifiedSheet = "[" + workbookName + "]" + sheetName;
        return new CellAddress(qualifiedSheet, refString, 0);
    }

    public static CellAddress of(String sheetName, String cellRef) {
        int i = 0;
        if (cellRef.charAt(i) == '$') i++;
        StringBuilder col = new StringBuilder();
        while (i < cellRef.length() && Character.isLetter(cellRef.charAt(i))) {
            col.append(cellRef.charAt(i++));
        }
        if (i < cellRef.length() && cellRef.charAt(i) == '$') i++;
        int row = Integer.parseInt(cellRef.substring(i));
        return new CellAddress(sheetName, col.toString(), row);
    }

    public String getSheetName() { return sheetName; }
    public String getColumn() { return column; }
    public int getRow() { return row; }
    public String getCellRef() { return column + row; }
    public String getFullAddress() { return sheetName + "!" + column + row; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CellAddress that)) return false;
        return row == that.row && sheetName.equals(that.sheetName) && column.equals(that.column);
    }

    @Override
    public int hashCode() { return Objects.hash(sheetName, column, row); }

    @Override
    public String toString() { return getFullAddress(); }
}
