package com.formuladebug.dependency;

import com.formuladebug.ast.node.*;
import com.formuladebug.ast.visitor.AstVisitor;
import com.formuladebug.excel.FormulaCell;
import com.formuladebug.parser.Parser;

import java.util.List;

public class GraphBuilder implements AstVisitor<Void> {
    private final DependencyGraph graph;
    private CellAddress currentCell;
    private String currentSheet;

    public GraphBuilder(DependencyGraph graph) {
        this.graph = graph;
    }

    public void buildFromFormulas(List<FormulaCell> formulas) {
        for (FormulaCell fc : formulas) {
            currentSheet = fc.getSheetName();
            currentCell = CellAddress.of(fc.getSheetName(), fc.getCellAddress());
            graph.addNode(currentCell);

            try {
                AstNode ast = Parser.parse(fc.getFormulaString());
                ast.accept(this);
            } catch (Exception e) {
                // Skip formulas that fail to parse
            }
        }
    }

    @Override
    public Void visitCellRef(CellRefNode node) {
        CellAddress target = new CellAddress(currentSheet, node.getColumn(), node.getRow());
        graph.addNode(target);
        graph.addEdge(new DependencyEdge(currentCell, target, false, "direct"));
        return null;
    }

    @Override
    public Void visitRange(RangeNode node) {
        CellRefNode start = node.getStart();
        CellRefNode end = node.getEnd();
        int startCol = start.getColumnIndex();
        int endCol = end.getColumnIndex();
        int startRow = start.getRow();
        int endRow = end.getRow();

        for (int r = startRow; r <= endRow; r++) {
            for (int c = startCol; c <= endCol; c++) {
                String col = columnIndexToString(c);
                CellAddress target = new CellAddress(currentSheet, col, r);
                graph.addNode(target);
                graph.addEdge(new DependencyEdge(currentCell, target, false, "range"));
            }
        }
        return null;
    }

    @Override
    public Void visitSheetRef(SheetRefNode node) {
        String prevSheet = currentSheet;
        currentSheet = node.getSheetName();
        node.getReference().accept(this);
        // Mark the last added edges as cross-sheet
        currentSheet = prevSheet;
        return null;
    }

    @Override
    public Void visitFunctionCall(FunctionCallNode node) {
        for (AstNode arg : node.getArguments()) {
            arg.accept(this);
        }
        return null;
    }

    @Override
    public Void visitBinaryOp(BinaryOpNode node) {
        node.getLeft().accept(this);
        node.getRight().accept(this);
        return null;
    }

    @Override
    public Void visitUnaryOp(UnaryOpNode node) {
        node.getOperand().accept(this);
        return null;
    }

    @Override
    public Void visitLambda(LambdaNode node) {
        node.getBody().accept(this);
        return null;
    }

    @Override
    public Void visitLet(LetNode node) {
        for (var b : node.getBindings()) b.getValue().accept(this);
        node.getBody().accept(this);
        return null;
    }

    @Override
    public Void visitExternalRef(ExternalRefNode node) {
        CellAddress externalTarget = CellAddress.external(node.getWorkbookName(), node.getSheetName(), node.toFormulaString());
        graph.addNode(externalTarget);
        graph.addEdge(new DependencyEdge(currentCell, externalTarget, true, "external"));
        return null;
    }

    @Override public Void visitLiteral(LiteralNode node) { return null; }
    @Override public Void visitArrayLiteral(ArrayLiteralNode node) { return null; }
    @Override public Void visitNameRef(NameRefNode node) { return null; }
    @Override public Void visitError(ErrorNode node) { return null; }

    private String columnIndexToString(int index) {
        StringBuilder sb = new StringBuilder();
        index++;
        while (index > 0) {
            index--;
            sb.insert(0, (char) ('A' + index % 26));
            index /= 26;
        }
        return sb.toString();
    }
}
