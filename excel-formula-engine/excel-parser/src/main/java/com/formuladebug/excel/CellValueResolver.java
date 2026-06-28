package com.formuladebug.excel;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellReference;

import java.util.HashMap;
import java.util.Map;

public class CellValueResolver {
    private final Workbook workbook;
    private final FormulaEvaluator evaluator;
    private final Map<String, Object> cache = new HashMap<>();

    public CellValueResolver(Workbook workbook) {
        this.workbook = workbook;
        this.evaluator = workbook.getCreationHelper().createFormulaEvaluator();
    }

    public Object getCellValue(String sheetName, String cellAddress) {
        String key = sheetName + "!" + cellAddress;
        if (cache.containsKey(key)) return cache.get(key);

        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) return null;

        CellReference ref = new CellReference(cellAddress);
        Row row = sheet.getRow(ref.getRow());
        if (row == null) return null;

        Cell cell = row.getCell(ref.getCol());
        if (cell == null) return null;

        Object value = extractValue(cell);
        cache.put(key, value);
        return value;
    }

    public Object getCellValue(String sheetName, int row, int col) {
        String address = new CellReference(row, col).formatAsString(false);
        return getCellValue(sheetName, address);
    }

    private Object extractValue(Cell cell) {
        return switch (cell.getCellType()) {
            case NUMERIC -> cell.getNumericCellValue();
            case STRING -> cell.getStringCellValue();
            case BOOLEAN -> cell.getBooleanCellValue();
            case ERROR -> "#ERROR";
            case FORMULA -> {
                try {
                    CellValue cv = evaluator.evaluate(cell);
                    yield switch (cv.getCellType()) {
                        case NUMERIC -> cv.getNumberValue();
                        case STRING -> cv.getStringValue();
                        case BOOLEAN -> cv.getBooleanValue();
                        case ERROR -> FormulaError.forInt(cv.getErrorValue()).getString();
                        default -> null;
                    };
                } catch (Exception e) {
                    yield "#ERROR:" + e.getMessage();
                }
            }
            case BLANK -> null;
            default -> null;
        };
    }

    public void clearCache() { cache.clear(); }
}
