package com.formuladebug.api.service;

import com.formuladebug.ast.node.AstNode;
import com.formuladebug.ast.visitor.AstJsonSerializer;
import com.formuladebug.dependency.DependencyGraph;
import com.formuladebug.dependency.GraphBuilder;
import com.formuladebug.errors.ErrorDetector;
import com.formuladebug.errors.ErrorFinding;
import com.formuladebug.evaluator.*;
import com.formuladebug.excel.*;
import com.formuladebug.parser.Parser;
import com.formuladebug.validator.BatchReport;
import com.formuladebug.validator.BatchValidator;

import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class WorkbookService {
    private final Map<String, WorkbookSession> sessions = new ConcurrentHashMap<>();
    private final AstJsonSerializer jsonSerializer = new AstJsonSerializer();
    private final BatchValidator batchValidator = new BatchValidator();
    private final ErrorDetector errorDetector = new ErrorDetector();

    public String uploadWorkbook(MultipartFile file) throws IOException {
        String id = UUID.randomUUID().toString();
        Path tempDir = Files.createTempDirectory("formula-debug-");
        File tempFile = tempDir.resolve(file.getOriginalFilename()).toFile();
        file.transferTo(tempFile);

        ExcelFileReader reader = new ExcelFileReader();
        Workbook workbook = reader.open(tempFile);

        FormulaExtractor extractor = new FormulaExtractor();
        List<FormulaCell> formulas = extractor.extractAll(workbook);

        ComplexityClassifier classifier = new ComplexityClassifier();
        formulas.forEach(classifier::classify);

        DependencyGraph graph = new DependencyGraph();
        new GraphBuilder(graph).buildFromFormulas(formulas);

        WorkbookSession session = new WorkbookSession(id, workbook, reader, formulas, graph);
        sessions.put(id, session);
        return id;
    }

    public WorkbookSession getSession(String id) {
        WorkbookSession session = sessions.get(id);
        if (session == null) throw new IllegalArgumentException("Workbook not found: " + id);
        return session;
    }

    public void deleteWorkbook(String id) throws IOException {
        WorkbookSession session = sessions.remove(id);
        if (session != null) session.close();
    }

    public Map<String, Object> parseFormula(String formula) {
        AstNode ast = Parser.parse(formula);
        Map<String, Object> result = new HashMap<>();
        result.put("ast", jsonSerializer.serialize(ast));
        result.put("formula", ast.toFormulaString());
        return result;
    }

    public Map<String, Object> getAst(String workbookId, String cellRef) {
        WorkbookSession session = getSession(workbookId);
        FormulaCell cell = session.findCell(cellRef);
        if (cell == null) throw new IllegalArgumentException("Cell not found: " + cellRef);

        AstNode ast = Parser.parse(cell.getFormulaString());
        Map<String, Object> result = new HashMap<>();
        result.put("ast", jsonSerializer.serialize(ast));
        result.put("formula", cell.getFormulaString());
        result.put("cell", cellRef);
        return result;
    }

    public EvaluationTrace evaluateStepByStep(String workbookId, String cellRef) {
        WorkbookSession session = getSession(workbookId);
        FormulaCell cell = session.findCell(cellRef);
        if (cell == null) throw new IllegalArgumentException("Cell not found: " + cellRef);

        AstNode ast = Parser.parse(cell.getFormulaString());
        CellValueResolver resolver = new CellValueResolver(session.getWorkbook());
        EvalContext ctx = new EvalContext(resolver, cell.getSheetName());
        StepEvaluator evaluator = new StepEvaluator(ctx);
        return evaluator.evaluate(ast);
    }

    public Map<String, Object> getDependencyGraph(String workbookId) {
        WorkbookSession session = getSession(workbookId);
        return session.getGraph().toJsonMap();
    }

    public List<Map<String, Object>> getCircularReferences(String workbookId) {
        WorkbookSession session = getSession(workbookId);
        var cycles = session.getGraph().detectCircularReferencesDetailed();
        List<Map<String, Object>> result = new ArrayList<>();
        for (var cycle : cycles) {
            Map<String, Object> cycleMap = new HashMap<>();
            cycleMap.put("path", cycle.getCyclePath());
            cycleMap.put("pathDescription", cycle.getPathDescription());
            cycleMap.put("involvedCells", new ArrayList<>(cycle.getInvolvedCells()));
            cycleMap.put("length", cycle.getCyclePath().size() - 1);
            result.add(cycleMap);
        }
        return result;
    }

    public List<ErrorFinding> analyzeErrors(String workbookId, String cellRef) {
        WorkbookSession session = getSession(workbookId);
        FormulaCell cell = session.findCell(cellRef);
        if (cell == null) return List.of();

        AstNode ast = Parser.parse(cell.getFormulaString());
        EvaluationTrace trace = evaluateStepByStep(workbookId, cellRef);
        return errorDetector.analyze(ast, cell.getFullAddress(), session.getGraph(), trace);
    }

    public BatchReport batchValidate(String workbookId) {
        WorkbookSession session = getSession(workbookId);
        return batchValidator.validate(session.getWorkbook());
    }

    public static class WorkbookSession {
        private final String id;
        private final Workbook workbook;
        private final ExcelFileReader reader;
        private final List<FormulaCell> formulas;
        private final DependencyGraph graph;

        public WorkbookSession(String id, Workbook workbook, ExcelFileReader reader,
                               List<FormulaCell> formulas, DependencyGraph graph) {
            this.id = id;
            this.workbook = workbook;
            this.reader = reader;
            this.formulas = formulas;
            this.graph = graph;
        }

        public String getId() { return id; }
        public Workbook getWorkbook() { return workbook; }
        public List<FormulaCell> getFormulas() { return formulas; }
        public DependencyGraph getGraph() { return graph; }

        public FormulaCell findCell(String cellRef) {
            return formulas.stream()
                    .filter(f -> f.getCellAddress().equalsIgnoreCase(cellRef) || f.getFullAddress().equalsIgnoreCase(cellRef))
                    .findFirst().orElse(null);
        }

        public void close() throws IOException { reader.close(); }
    }
}
