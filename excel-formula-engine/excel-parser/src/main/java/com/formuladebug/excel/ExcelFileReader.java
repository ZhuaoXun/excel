package com.formuladebug.excel;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ExcelFileReader {
    private Workbook workbook;
    private String fileName;

    public Workbook open(File file) throws IOException {
        this.fileName = file.getName();
        try (FileInputStream fis = new FileInputStream(file)) {
            if (fileName.endsWith(".xlsx")) {
                this.workbook = new XSSFWorkbook(fis);
            } else if (fileName.endsWith(".xls")) {
                this.workbook = new HSSFWorkbook(fis);
            } else {
                throw new IOException("Unsupported file format: " + fileName);
            }
        }
        return workbook;
    }

    public Workbook getWorkbook() { return workbook; }
    public String getFileName() { return fileName; }

    public List<String> getSheetNames() {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
            names.add(workbook.getSheetName(i));
        }
        return names;
    }

    public void close() throws IOException {
        if (workbook != null) {
            workbook.close();
        }
    }
}
