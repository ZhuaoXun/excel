package com.formuladebug.ast.visitor;

import com.formuladebug.ast.node.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public class AstJsonSerializer implements AstVisitor<ObjectNode> {
    private final ObjectMapper mapper = new ObjectMapper();

    public ObjectNode serialize(AstNode node) {
        return node.accept(this);
    }

    @Override
    public ObjectNode visitLiteral(LiteralNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "Literal");
        obj.put("nodeId", node.getNodeId());
        obj.put("literalType", node.getLiteralType().name());
        obj.putPOJO("value", node.getValue());
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitCellRef(CellRefNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "CellRef");
        obj.put("nodeId", node.getNodeId());
        obj.put("column", node.getColumn());
        obj.put("row", node.getRow());
        obj.put("colAbsolute", node.isColAbsolute());
        obj.put("rowAbsolute", node.isRowAbsolute());
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitRange(RangeNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "Range");
        obj.put("nodeId", node.getNodeId());
        obj.set("start", node.getStart().accept(this));
        obj.set("end", node.getEnd().accept(this));
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitSheetRef(SheetRefNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "SheetRef");
        obj.put("nodeId", node.getNodeId());
        obj.put("sheetName", node.getSheetName());
        obj.set("reference", node.getReference().accept(this));
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitExternalRef(ExternalRefNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "ExternalRef");
        obj.put("nodeId", node.getNodeId());
        obj.put("workbookName", node.getWorkbookName());
        obj.put("sheetName", node.getSheetName());
        obj.put("resolved", node.isResolved());
        if (node.getUnresolvedReason() != null) {
            obj.put("unresolvedReason", node.getUnresolvedReason());
        }
        obj.set("reference", node.getReference().accept(this));
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitFunctionCall(FunctionCallNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "FunctionCall");
        obj.put("nodeId", node.getNodeId());
        obj.put("functionName", node.getFunctionName());
        ArrayNode args = mapper.createArrayNode();
        for (AstNode arg : node.getArguments()) {
            args.add(arg.accept(this));
        }
        obj.set("arguments", args);
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitBinaryOp(BinaryOpNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "BinaryOp");
        obj.put("nodeId", node.getNodeId());
        obj.put("operator", node.getOperator().getSymbol());
        obj.set("left", node.getLeft().accept(this));
        obj.set("right", node.getRight().accept(this));
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitUnaryOp(UnaryOpNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "UnaryOp");
        obj.put("nodeId", node.getNodeId());
        obj.put("operator", node.getOperator().name());
        obj.set("operand", node.getOperand().accept(this));
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitLambda(LambdaNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "Lambda");
        obj.put("nodeId", node.getNodeId());
        ArrayNode params = mapper.createArrayNode();
        node.getParameters().forEach(params::add);
        obj.set("parameters", params);
        obj.set("body", node.getBody().accept(this));
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitLet(LetNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "Let");
        obj.put("nodeId", node.getNodeId());
        ArrayNode bindings = mapper.createArrayNode();
        for (var entry : node.getBindings()) {
            ObjectNode b = mapper.createObjectNode();
            b.put("name", entry.getKey());
            b.set("value", entry.getValue().accept(this));
            bindings.add(b);
        }
        obj.set("bindings", bindings);
        obj.set("body", node.getBody().accept(this));
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitArrayLiteral(ArrayLiteralNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "ArrayLiteral");
        obj.put("nodeId", node.getNodeId());
        ArrayNode rows = mapper.createArrayNode();
        for (var row : node.getRows()) {
            ArrayNode rowArr = mapper.createArrayNode();
            for (AstNode cell : row) {
                rowArr.add(cell.accept(this));
            }
            rows.add(rowArr);
        }
        obj.set("rows", rows);
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitNameRef(NameRefNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "NameRef");
        obj.put("nodeId", node.getNodeId());
        obj.put("name", node.getName());
        obj.put("formula", node.toFormulaString());
        return obj;
    }

    @Override
    public ObjectNode visitError(ErrorNode node) {
        ObjectNode obj = mapper.createObjectNode();
        obj.put("type", "Error");
        obj.put("nodeId", node.getNodeId());
        obj.put("errorMessage", node.getErrorMessage());
        obj.put("partialContent", node.getPartialContent());
        return obj;
    }
}
