package com.formuladebug.excel;

import com.formuladebug.ast.node.*;
import com.formuladebug.ast.visitor.AstVisitor;
import com.formuladebug.parser.Parser;

public class ComplexityClassifier implements AstVisitor<Integer> {
    private int nestingDepth;
    private int crossSheetCount;
    private int functionCount;
    private int referenceCount;

    public int classify(FormulaCell cell) {
        try {
            AstNode ast = Parser.parse(cell.getFormulaString());
            reset();
            int treeComplexity = ast.accept(this);
            int score = nestingDepth * 2 + crossSheetCount * 3 + functionCount + (int)(referenceCount * 0.5);
            cell.setComplexityScore(score);
            return score;
        } catch (Exception e) {
            cell.setComplexityScore(0);
            return 0;
        }
    }

    private void reset() {
        nestingDepth = 0;
        crossSheetCount = 0;
        functionCount = 0;
        referenceCount = 0;
    }

    @Override
    public Integer visitFunctionCall(FunctionCallNode node) {
        functionCount++;
        int maxChildDepth = 0;
        for (AstNode arg : node.getArguments()) {
            int childDepth = arg.accept(this);
            maxChildDepth = Math.max(maxChildDepth, childDepth);
        }
        nestingDepth = Math.max(nestingDepth, maxChildDepth + 1);
        return maxChildDepth + 1;
    }

    @Override
    public Integer visitSheetRef(SheetRefNode node) {
        crossSheetCount++;
        referenceCount++;
        return node.getReference().accept(this);
    }

    @Override public Integer visitCellRef(CellRefNode node) { referenceCount++; return 0; }
    @Override public Integer visitRange(RangeNode node) { referenceCount++; return 0; }
    @Override public Integer visitLiteral(LiteralNode node) { return 0; }
    @Override public Integer visitBinaryOp(BinaryOpNode node) {
        int l = node.getLeft().accept(this);
        int r = node.getRight().accept(this);
        return Math.max(l, r);
    }
    @Override public Integer visitUnaryOp(UnaryOpNode node) { return node.getOperand().accept(this); }
    @Override public Integer visitLambda(LambdaNode node) { return node.getBody().accept(this) + 1; }
    @Override public Integer visitLet(LetNode node) { return node.getBody().accept(this) + 1; }
    @Override public Integer visitArrayLiteral(ArrayLiteralNode node) { return 1; }
    @Override public Integer visitExternalRef(ExternalRefNode node) {
        crossSheetCount++;
        referenceCount++;
        return node.getReference().accept(this);
    }
    @Override public Integer visitNameRef(NameRefNode node) { referenceCount++; return 0; }
    @Override public Integer visitError(ErrorNode node) { return 0; }
}
