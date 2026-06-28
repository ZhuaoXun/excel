package com.formuladebug.errors.rules;

import com.formuladebug.ast.node.*;
import com.formuladebug.ast.visitor.AstVisitor;
import com.formuladebug.dependency.DependencyGraph;
import com.formuladebug.errors.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class LogicRules implements AstVisitor<Void> {
    private static final Set<String> VOLATILE_FUNCTIONS = Set.of("NOW", "TODAY", "RAND", "RANDBETWEEN", "OFFSET", "INDIRECT");

    private final List<ErrorFinding> findings = new ArrayList<>();
    private String currentCell;
    private int ifNestingDepth;

    public List<ErrorFinding> check(AstNode ast, String cellAddress, DependencyGraph graph) {
        findings.clear();
        this.currentCell = cellAddress;
        this.ifNestingDepth = 0;

        ast.accept(this);

        // Check circular references from graph
        if (graph != null) {
            var cycles = graph.detectCircularReferences();
            for (var cycle : cycles) {
                if (cycle.stream().anyMatch(c -> c.getFullAddress().equals(cellAddress))) {
                    findings.add(ErrorFinding.builder()
                            .ruleId("LOG-001").cell(cellAddress).layer(ErrorLayer.LOGIC)
                            .severity(ErrorSeverity.ERROR)
                            .message("Circular reference detected involving " + cycle.size() + " cells")
                            .suggestion("Break the circular dependency by using a helper cell or restructuring the formula")
                            .fragment(cellAddress)
                            .build());
                }
            }
        }
        return new ArrayList<>(findings);
    }

    @Override
    public Void visitFunctionCall(FunctionCallNode node) {
        String name = node.getFunctionName();

        // Check volatile function usage
        if (VOLATILE_FUNCTIONS.contains(name)) {
            findings.add(ErrorFinding.builder()
                    .ruleId("LOG-004").cell(currentCell).layer(ErrorLayer.LOGIC)
                    .severity(ErrorSeverity.WARNING)
                    .message("Volatile function " + name + " triggers recalculation on every change")
                    .suggestion("Consider caching the volatile result in a separate cell if used in array formulas")
                    .fragment(node.toFormulaString())
                    .build());
        }

        // Check deeply nested IF
        if (name.equals("IF")) {
            ifNestingDepth++;
            if (ifNestingDepth > 7) {
                findings.add(ErrorFinding.builder()
                        .ruleId("LOG-006").cell(currentCell).layer(ErrorLayer.LOGIC)
                        .severity(ErrorSeverity.INFO)
                        .message("IF nesting depth exceeds 7 levels")
                        .suggestion("Replace deeply nested IF with IFS() or SWITCH() for readability")
                        .fragment(node.toFormulaString())
                        .build());
            }
            for (AstNode arg : node.getArguments()) arg.accept(this);
            ifNestingDepth--;
            return null;
        }

        // Check dead IF branches (constant condition)
        if (name.equals("IF") && !node.getArguments().isEmpty()) {
            AstNode condition = node.getArguments().get(0);
            if (condition instanceof LiteralNode lit && lit.getLiteralType() == LiteralNode.LiteralType.BOOLEAN) {
                findings.add(ErrorFinding.builder()
                        .ruleId("LOG-002").cell(currentCell).layer(ErrorLayer.LOGIC)
                        .severity(ErrorSeverity.WARNING)
                        .message("IF condition is always " + lit.getValue() + " — branch is dead code")
                        .suggestion("Simplify by removing the IF and keeping only the active branch")
                        .fragment(node.toFormulaString())
                        .build());
            }
        }

        // Check LAMBDA unused parameters
        if (name.equals("LAMBDA")) {
            // Handled in visitLambda
        }

        for (AstNode arg : node.getArguments()) arg.accept(this);
        return null;
    }

    @Override
    public Void visitLambda(LambdaNode node) {
        String bodyStr = node.getBody().toFormulaString();
        for (String param : node.getParameters()) {
            if (!bodyStr.contains(param)) {
                findings.add(ErrorFinding.builder()
                        .ruleId("LOG-009").cell(currentCell).layer(ErrorLayer.LOGIC)
                        .severity(ErrorSeverity.INFO)
                        .message("LAMBDA parameter '" + param + "' is never used in the body")
                        .suggestion("Remove unused parameter or check if it should be referenced")
                        .fragment(node.toFormulaString())
                        .build());
            }
        }
        node.getBody().accept(this);
        return null;
    }

    @Override public Void visitBinaryOp(BinaryOpNode node) { node.getLeft().accept(this); node.getRight().accept(this); return null; }
    @Override public Void visitUnaryOp(UnaryOpNode node) { node.getOperand().accept(this); return null; }
    @Override public Void visitLiteral(LiteralNode node) { return null; }
    @Override public Void visitCellRef(CellRefNode node) { return null; }
    @Override public Void visitRange(RangeNode node) { return null; }
    @Override public Void visitSheetRef(SheetRefNode node) { node.getReference().accept(this); return null; }
    @Override public Void visitExternalRef(ExternalRefNode node) { node.getReference().accept(this); return null; }
    @Override public Void visitLet(LetNode node) { node.getBody().accept(this); return null; }
    @Override public Void visitArrayLiteral(ArrayLiteralNode node) { return null; }
    @Override public Void visitNameRef(NameRefNode node) { return null; }
    @Override public Void visitError(ErrorNode node) { return null; }
}
