package com.formuladebug.excel;

public class FormulaCell {
    private final String sheetName;
    private final String cellAddress;
    private final String formulaString;
    private final int row;
    private final int column;
    private int complexityScore;

    public FormulaCell(String sheetName, String cellAddress, String formulaString, int row, int column) {
        this.sheetName = sheetName;
        this.cellAddress = cellAddress;
        this.formulaString = formulaString;
        this.row = row;
        this.column = column;
    }

    public String getSheetName() { return sheetName; }
    public String getCellAddress() { return cellAddress; }
    public String getFormulaString() { return formulaString; }
    public int getRow() { return row; }
    public int getColumn() { return column; }
    public int getComplexityScore() { return complexityScore; }
    public void setComplexityScore(int score) { this.complexityScore = score; }

    public String getFullAddress() { return sheetName + "!" + cellAddress; }
}
