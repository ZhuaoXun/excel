package com.formuladebug.api.controller;

import com.formuladebug.api.service.WorkbookService;
import com.formuladebug.dependency.DependencyGraph;
import com.formuladebug.errors.ErrorFinding;
import com.formuladebug.evaluator.EvaluationStep;
import com.formuladebug.evaluator.EvaluationTrace;
import com.formuladebug.validator.BatchReport;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
public class FormulaController {
    private final WorkbookService workbookService;

    public FormulaController(WorkbookService workbookService) {
        this.workbookService = workbookService;
    }

    @PostMapping("/formulas/parse")
    public ResponseEntity<Map<String, Object>> parseFormula(@RequestBody Map<String, String> request) {
        String formula = request.get("formula");
        if (formula == null || formula.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "formula is required"));
        }
        try {
            Map<String, Object> result = workbookService.parseFormula(formula);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/workbooks/{id}/cells/{cellRef}/ast")
    public ResponseEntity<Map<String, Object>> getCellAst(
            @PathVariable String id, @PathVariable String cellRef) {
        try {
            Map<String, Object> result = workbookService.getAst(id, cellRef);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/workbooks/{id}/debug/evaluate")
    public ResponseEntity<Map<String, Object>> evaluateStepByStep(
            @PathVariable String id, @RequestBody Map<String, String> request) {
        String cellRef = request.get("cellRef");
        try {
            EvaluationTrace trace = workbookService.evaluateStepByStep(id, cellRef);
            Map<String, Object> result = new HashMap<>();
            result.put("finalResult", trace.getFinalResult() != null ? trace.getFinalResult().toString() : null);
            result.put("stepCount", trace.getStepCount());
            result.put("hasErrors", trace.hasErrors());
            result.put("errors", trace.getErrors());
            result.put("steps", trace.getSteps().stream().map(this::stepToMap).collect(Collectors.toList()));
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/workbooks/{id}/cells/{cellRef}/errors")
    public ResponseEntity<List<Map<String, Object>>> getErrors(
            @PathVariable String id, @PathVariable String cellRef) {
        List<ErrorFinding> findings = workbookService.analyzeErrors(id, cellRef);
        List<Map<String, Object>> result = findings.stream().map(this::findingToMap).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/workbooks/{id}/dependencies/graph")
    public ResponseEntity<Map<String, Object>> getDependencyGraph(@PathVariable String id) {
        Map<String, Object> graph = workbookService.getDependencyGraph(id);
        return ResponseEntity.ok(graph);
    }

    @GetMapping("/workbooks/{id}/dependencies/circular")
    public ResponseEntity<Map<String, Object>> getCircularReferences(@PathVariable String id) {
        try {
            List<Map<String, Object>> cycles = workbookService.getCircularReferences(id);
            Map<String, Object> result = new HashMap<>();
            result.put("hasCycles", !cycles.isEmpty());
            result.put("cycleCount", cycles.size());
            result.put("cycles", cycles);
            // Flatten all involved cells for frontend highlighting
            List<String> allInvolvedCells = cycles.stream()
                    .flatMap(c -> ((List<String>) c.get("involvedCells")).stream())
                    .distinct()
                    .collect(Collectors.toList());
            result.put("highlightCells", allInvolvedCells);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/workbooks/{id}/validate")
    public ResponseEntity<Map<String, Object>> batchValidate(@PathVariable String id) {
        try {
            BatchReport report = workbookService.batchValidate(id);
            Map<String, Object> result = new HashMap<>();
            result.put("totalFormulas", report.getTotalFormulas());
            result.put("errorCount", report.getErrorCount());
            result.put("warningCount", report.getWarningCount());
            result.put("infoCount", report.getInfoCount());
            result.put("findings", report.getFindings().stream().map(this::findingToMap).collect(Collectors.toList()));
            result.put("duplicateGroups", report.getDuplicateGroups());
            result.put("heatmapData", report.getHeatmapData());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private Map<String, Object> stepToMap(EvaluationStep step) {
        Map<String, Object> map = new HashMap<>();
        map.put("nodeId", step.getNodeId());
        map.put("expression", step.getSubExpression());
        map.put("result", step.getResult() != null ? step.getResult().toString() : null);
        map.put("depth", step.getDepth());
        return map;
    }

    private Map<String, Object> findingToMap(ErrorFinding f) {
        Map<String, Object> map = new HashMap<>();
        map.put("ruleId", f.getRuleId());
        map.put("cell", f.getCellAddress());
        map.put("layer", f.getLayer().name());
        map.put("severity", f.getSeverity().name());
        map.put("message", f.getMessage());
        map.put("suggestion", f.getSuggestion());
        map.put("fragment", f.getFormulaFragment());
        return map;
    }
}
