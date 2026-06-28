package com.formuladebug.validator;

import com.formuladebug.ast.node.AstNode;
import com.formuladebug.dependency.DependencyGraph;
import com.formuladebug.dependency.GraphBuilder;
import com.formuladebug.errors.*;
import com.formuladebug.excel.ComplexityClassifier;
import com.formuladebug.excel.FormulaCell;
import com.formuladebug.excel.FormulaExtractor;
import com.formuladebug.parser.Parser;

import org.apache.poi.ss.usermodel.Workbook;

import java.util.*;
import java.util.stream.Collectors;

public class BatchValidator {
    private final FormulaExtractor extractor = new FormulaExtractor();
    private final ComplexityClassifier classifier = new ComplexityClassifier();
    private final ErrorDetector errorDetector = new ErrorDetector();

    public BatchReport validate(Workbook workbook) {
        List<FormulaCell> formulas = extractor.extractAll(workbook);

        // Build dependency graph
        DependencyGraph graph = new DependencyGraph();
        GraphBuilder graphBuilder = new GraphBuilder(graph);
        graphBuilder.buildFromFormulas(formulas);

        // Classify complexity
        for (FormulaCell fc : formulas) {
            classifier.classify(fc);
        }

        // Run error detection on all formulas
        List<ErrorFinding> allFindings = new ArrayList<>();
        for (FormulaCell fc : formulas) {
            try {
                AstNode ast = Parser.parse(fc.getFormulaString());
                List<ErrorFinding> findings = errorDetector.analyze(ast, fc.getFullAddress(), graph, null);
                allFindings.addAll(findings);
            } catch (Exception e) {
                allFindings.add(ErrorFinding.builder()
                        .ruleId("SYN-001").cell(fc.getFullAddress())
                        .layer(ErrorLayer.SYNTAX).severity(ErrorSeverity.ERROR)
                        .message("Failed to parse formula: " + e.getMessage())
                        .suggestion("Check formula syntax")
                        .fragment(fc.getFormulaString())
                        .build());
            }
        }

        // Detect duplicates
        List<BatchReport.DuplicateGroup> duplicates = detectDuplicates(formulas);

        // Generate heatmap data
        Map<String, Integer> heatmap = new LinkedHashMap<>();
        for (FormulaCell fc : formulas) {
            heatmap.put(fc.getFullAddress(), fc.getComplexityScore());
        }

        // Build report
        BatchReport report = new BatchReport();
        report.setTotalFormulas(formulas.size());
        report.setFindings(allFindings);
        report.setErrorCount((int) allFindings.stream().filter(f -> f.getSeverity() == ErrorSeverity.ERROR).count());
        report.setWarningCount((int) allFindings.stream().filter(f -> f.getSeverity() == ErrorSeverity.WARNING).count());
        report.setInfoCount((int) allFindings.stream().filter(f -> f.getSeverity() == ErrorSeverity.INFO).count());
        report.setDuplicateGroups(duplicates);
        report.setHeatmapData(heatmap);
        return report;
    }

    private List<BatchReport.DuplicateGroup> detectDuplicates(List<FormulaCell> formulas) {
        Map<String, List<String>> hashToAddresses = new LinkedHashMap<>();
        for (FormulaCell fc : formulas) {
            try {
                AstNode ast = Parser.parse(fc.getFormulaString());
                String hash = computeStructuralHash(ast);
                hashToAddresses.computeIfAbsent(hash, k -> new ArrayList<>()).add(fc.getFullAddress());
            } catch (Exception e) {
                // Skip unparseable formulas
            }
        }

        return hashToAddresses.entrySet().stream()
                .filter(e -> e.getValue().size() > 1)
                .map(e -> new BatchReport.DuplicateGroup(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

    private String computeStructuralHash(AstNode node) {
        // Structural hash ignoring cell positions
        StringBuilder sb = new StringBuilder();
        buildStructuralHash(node, sb);
        return sb.toString();
    }

    private void buildStructuralHash(AstNode node, StringBuilder sb) {
        sb.append(node.getClass().getSimpleName()).append("(");
        for (AstNode child : node.getChildren()) {
            buildStructuralHash(child, sb);
            sb.append(",");
        }
        sb.append(")");
    }
}
