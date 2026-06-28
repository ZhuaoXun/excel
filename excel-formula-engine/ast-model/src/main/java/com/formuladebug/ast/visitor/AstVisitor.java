package com.formuladebug.ast.visitor;

import com.formuladebug.ast.node.*;

public interface AstVisitor<T> {
    T visitLiteral(LiteralNode node);
    T visitCellRef(CellRefNode node);
    T visitRange(RangeNode node);
    T visitSheetRef(SheetRefNode node);
    T visitExternalRef(ExternalRefNode node);
    T visitFunctionCall(FunctionCallNode node);
    T visitBinaryOp(BinaryOpNode node);
    T visitUnaryOp(UnaryOpNode node);
    T visitLambda(LambdaNode node);
    T visitLet(LetNode node);
    T visitArrayLiteral(ArrayLiteralNode node);
    T visitNameRef(NameRefNode node);
    T visitError(ErrorNode node);
}
