package com.formuladebug.api.controller;

import com.formuladebug.api.service.WorkbookService;
import com.formuladebug.excel.FormulaCell;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/workbooks")
public class WorkbookController {
    private final WorkbookService workbookService;

    public WorkbookController(WorkbookService workbookService) {
        this.workbookService = workbookService;
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        try {
            String id = workbookService.uploadWorkbook(file);
            var session = workbookService.getSession(id);
            Map<String, Object> response = new HashMap<>();
            response.put("id", id);
            response.put("fileName", file.getOriginalFilename());
            response.put("formulaCount", session.getFormulas().size());
            response.put("sheets", session.getWorkbook().getNumberOfSheets());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getWorkbook(@PathVariable String id) {
        try {
            var session = workbookService.getSession(id);
            Map<String, Object> info = new HashMap<>();
            info.put("id", id);
            info.put("formulaCount", session.getFormulas().size());
            List<String> sheets = new ArrayList<>();
            for (int i = 0; i < session.getWorkbook().getNumberOfSheets(); i++) {
                sheets.add(session.getWorkbook().getSheetName(i));
            }
            info.put("sheets", sheets);
            return ResponseEntity.ok(info);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{id}/formulas")
    public ResponseEntity<List<Map<String, Object>>> getFormulas(
            @PathVariable String id,
            @RequestParam(required = false) String sheet,
            @RequestParam(required = false, defaultValue = "0") int minComplexity) {
        var session = workbookService.getSession(id);
        List<Map<String, Object>> result = session.getFormulas().stream()
                .filter(f -> sheet == null || f.getSheetName().equals(sheet))
                .filter(f -> f.getComplexityScore() >= minComplexity)
                .map(this::formulaCellToMap)
                .collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWorkbook(@PathVariable String id) {
        try {
            workbookService.deleteWorkbook(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    private Map<String, Object> formulaCellToMap(FormulaCell fc) {
        Map<String, Object> map = new HashMap<>();
        map.put("sheet", fc.getSheetName());
        map.put("address", fc.getCellAddress());
        map.put("fullAddress", fc.getFullAddress());
        map.put("formula", fc.getFormulaString());
        map.put("complexity", fc.getComplexityScore());
        return map;
    }
}
