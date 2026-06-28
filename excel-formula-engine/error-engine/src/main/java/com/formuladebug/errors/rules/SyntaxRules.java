package com.formuladebug.errors.rules;

import com.formuladebug.ast.node.*;
import com.formuladebug.ast.visitor.AstVisitor;
import com.formuladebug.errors.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class SyntaxRules implements AstVisitor<Void> {
    private static final Set<String> KNOWN_FUNCTIONS = Set.of(
            "SUM", "AVERAGE", "COUNT", "COUNTA", "MIN", "MAX", "IF", "AND", "OR", "NOT",
            "VLOOKUP", "HLOOKUP", "INDEX", "MATCH", "XLOOKUP", "XMATCH", "IFERROR", "IFNA",
            "LEFT", "RIGHT", "MID", "LEN", "TRIM", "UPPER", "LOWER", "CONCATENATE", "CONCAT",
            "TEXT", "VALUE", "FIND", "SUBSTITUTE", "ROUND", "ROUNDUP", "ROUNDDOWN",
            "ABS", "INT", "MOD", "POWER", "SQRT", "LOG", "LN", "EXP",
            "DATE", "TODAY", "NOW", "YEAR", "MONTH", "DAY", "DATEDIF",
            "SUMIF", "SUMIFS", "COUNTIF", "COUNTIFS", "AVERAGEIF", "AVERAGEIFS",
            "OFFSET", "INDIRECT", "ROW", "COLUMN", "ROWS", "COLUMNS",
            "LAMBDA", "LET", "MAP", "REDUCE", "SCAN", "MAKEARRAY",
            "FILTER", "SORT", "SORTBY", "UNIQUE", "SEQUENCE", "RANDARRAY",
            "CHOOSECOLS", "CHOOSEROWS", "TOCOL", "TOROW", "WRAPROWS", "WRAPCOLS",
            "TAKE", "DROP", "EXPAND", "HSTACK", "VSTACK",
            "IFS", "SWITCH", "CHOOSE", "TRUE", "FALSE", "ISBLANK", "ISERROR", "ISNA",
            "SUMPRODUCT", "TRANSPOSE", "LARGE", "SMALL", "RANK"
    );

    private final List<ErrorFinding> findings = new ArrayList<>();
    private String currentCell;

    public List<ErrorFinding> check(AstNode ast, String cellAddress) {
        findings.clear();
        this.currentCell = cellAddress;
        ast.accept(this);
        return new ArrayList<>(findings);
    }

    @Override
    public Void visitFunctionCall(FunctionCallNode node) {
        if (!KNOWN_FUNCTIONS.contains(node.getFunctionName())) {
            findings.add(ErrorFinding.builder()
                    .ruleId("SYN-002").cell(currentCell).layer(ErrorLayer.SYNTAX)
                    .severity(ErrorSeverity.ERROR)
                    .message("Unknown function: " + node.getFunctionName())
                    .suggestion("Check spelling. Did you mean: " + findSimilar(node.getFunctionName()))
                    .fragment(node.toFormulaString())
                    .build());
        }

        checkArgCount(node);

        for (AstNode arg : node.getArguments()) arg.accept(this);
        return null;
    }

    private void checkArgCount(FunctionCallNode node) {
        int argc = node.getArguments().size();
        String name = node.getFunctionName();
        String expected = null;

        switch (name) {
            case "IF" -> { if (argc < 2 || argc > 3) expected = "2-3"; }
            case "VLOOKUP" -> { if (argc < 3 || argc > 4) expected = "3-4"; }
            case "INDEX" -> { if (argc < 2 || argc > 3) expected = "2-3"; }
            case "MATCH" -> { if (argc < 2 || argc > 3) expected = "2-3"; }
            case "LEFT", "RIGHT" -> { if (argc < 1 || argc > 2) expected = "1-2"; }
            case "MID" -> { if (argc != 3) expected = "3"; }
            case "ROUND" -> { if (argc < 1 || argc > 2) expected = "1-2"; }
            case "SUM", "AVERAGE", "MIN", "MAX", "COUNT", "COUNTA" -> { if (argc < 1) expected = "at least 1"; }
        }

        if (expected != null) {
            findings.add(ErrorFinding.builder()
                    .ruleId("SYN-003").cell(currentCell).layer(ErrorLayer.SYNTAX)
                    .severity(ErrorSeverity.ERROR)
                    .message(name + " expects " + expected + " arguments, got " + argc)
                    .suggestion("Adjust the number of arguments for " + name)
                    .fragment(node.toFormulaString())
                    .build());
        }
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

    @Override public Void visitLiteral(LiteralNode node) { return null; }
    @Override public Void visitCellRef(CellRefNode node) { return null; }
    @Override public Void visitRange(RangeNode node) { return null; }
    @Override public Void visitSheetRef(SheetRefNode node) { node.getReference().accept(this); return null; }
    @Override public Void visitLambda(LambdaNode node) { node.getBody().accept(this); return null; }
    @Override public Void visitLet(LetNode node) { node.getBody().accept(this); return null; }
    @Override public Void visitArrayLiteral(ArrayLiteralNode node) { return null; }
    @Override public Void visitExternalRef(ExternalRefNode node) {
        if (!node.isResolved()) {
            findings.add(ErrorFinding.builder()
                    .ruleId("SYN-004").cell(currentCell).layer(ErrorLayer.SYNTAX)
                    .severity(ErrorSeverity.WARNING)
                    .message("Unresolved external reference: [" + node.getWorkbookName() + "]"
                            + node.getSheetName())
                    .suggestion(node.getUnresolvedReason())
                    .fragment(node.toFormulaString())
                    .build());
        }
        node.getReference().accept(this);
        return null;
    }
    @Override public Void visitNameRef(NameRefNode node) { return null; }
    @Override public Void visitError(ErrorNode node) {
        findings.add(ErrorFinding.builder()
                .ruleId("SYN-001").cell(currentCell).layer(ErrorLayer.SYNTAX)
                .severity(ErrorSeverity.ERROR)
                .message("Parse error: " + node.getErrorMessage())
                .suggestion("Check formula syntax near: " + node.getPartialContent())
                .fragment(node.getPartialContent())
                .build());
        return null;
    }

    private String findSimilar(String name) {
        int minDist = Integer.MAX_VALUE;
        String best = "";
        for (String fn : KNOWN_FUNCTIONS) {
            int dist = editDistance(name, fn);
            if (dist < minDist) { minDist = dist; best = fn; }
        }
        return best;
    }

    private int editDistance(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;
        for (int i = 1; i <= a.length(); i++)
            for (int j = 1; j <= b.length(); j++)
                dp[i][j] = Math.min(dp[i-1][j-1] + (a.charAt(i-1) == b.charAt(j-1) ? 0 : 1),
                        Math.min(dp[i-1][j] + 1, dp[i][j-1] + 1));
        return dp[a.length()][b.length()];
    }
}
