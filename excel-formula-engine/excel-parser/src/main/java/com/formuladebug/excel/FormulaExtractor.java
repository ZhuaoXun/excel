package com.formuladebug.excel;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellReference;

import java.util.ArrayList;
import java.util.List;

public class FormulaExtractor {

    public List<FormulaCell> extractAll(Workbook workbook) {
        List<FormulaCell> formulas = new ArrayList<>();
        for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
            Sheet sheet = workbook.getSheetAt(i);
            String sheetName = sheet.getSheetName();
            extractFromSheet(sheet, sheetName, formulas);
        }
        return formulas;
    }

    public List<FormulaCell> extractFromSheet(Workbook workbook, String sheetName) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) return List.of();
        List<FormulaCell> formulas = new ArrayList<>();
        extractFromSheet(sheet, sheetName, formulas);
        return formulas;
    }

    private void extractFromSheet(Sheet sheet, String sheetName, List<FormulaCell> formulas) {
        for (Row row : sheet) {
            for (Cell cell : row) {
                if (cell.getCellType() == CellType.FORMULA) {
                    String address = new CellReference(cell).formatAsString(false);
                    String formula = cell.getCellFormula();
                    FormulaCell fc = new FormulaCell(
                            sheetName, address, formula,
                            cell.getRowIndex(), cell.getColumnIndex()
                    );
                    formulas.add(fc);
                }
            }
        }
    }
}
