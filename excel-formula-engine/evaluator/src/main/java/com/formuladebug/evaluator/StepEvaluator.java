package com.formuladebug.evaluator;

import com.formuladebug.ast.Operator;
import com.formuladebug.ast.node.*;
import com.formuladebug.ast.visitor.AstVisitor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StepEvaluator implements AstVisitor<Value> {
    private final EvalContext context;
    private final ExcelFunctionRegistry functionRegistry;
    private final EvaluationTrace trace;
    private int currentDepth;
    private int stepIndex;
    private int breakAtStep = -1;
    private boolean stopped;

    public StepEvaluator(EvalContext context) {
        this.context = context;
        this.functionRegistry = new ExcelFunctionRegistry();
        this.trace = new EvaluationTrace();
        this.currentDepth = 0;
        this.stepIndex = 0;
        this.stopped = false;
    }

    public EvaluationTrace evaluate(AstNode root) {
        try {
            Value result = root.accept(this);
            trace.setFinalResult(result);
        } catch (EvalException e) {
            trace.addError(e.getMessage());
            trace.setFinalResult(Value.error(e.getMessage()));
        }
        return trace;
    }

    public void setBreakAtStep(int step) { this.breakAtStep = step; }
    public boolean isStopped() { return stopped; }
    public EvaluationTrace getTrace() { return trace; }

    private Value recordStep(AstNode node, Value result) {
        long now = System.nanoTime();
        trace.addStep(new EvaluationStep(
                node.getNodeId(), node.toFormulaString(), result, currentDepth, now
        ));
        stepIndex++;
        if (breakAtStep >= 0 && stepIndex >= breakAtStep) {
            stopped = true;
        }
        return result;
    }

    @Override
    public Value visitLiteral(LiteralNode node) {
        Value val = switch (node.getLiteralType()) {
            case NUMBER -> Value.number((Double) node.getValue());
            case STRING -> Value.text((String) node.getValue());
            case BOOLEAN -> Value.bool((Boolean) node.getValue());
            case ERROR -> Value.error(node.getValue().toString());
        };
        return recordStep(node, val);
    }

    @Override
    public Value visitCellRef(CellRefNode node) {
        String sheet = context.getCurrentSheet();
        Object raw = context.getValueResolver().getCellValue(sheet, node.toFormulaString());
        Value val = rawToValue(raw);
        return recordStep(node, val);
    }

    @Override
    public Value visitRange(RangeNode node) {
        return recordStep(node, Value.text(node.toFormulaString()));
    }

    @Override
    public Value visitSheetRef(SheetRefNode node) {
        String sheet = node.getSheetName();
        AstNode ref = node.getReference();
        if (ref instanceof CellRefNode cellRef) {
            Object raw = context.getValueResolver().getCellValue(sheet, cellRef.toFormulaString());
            Value val = rawToValue(raw);
            return recordStep(node, val);
        }
        return recordStep(node, Value.text(node.toFormulaString()));
    }

    @Override
    public Value visitFunctionCall(FunctionCallNode node) {
        currentDepth++;
        List<Value> argValues = new ArrayList<>();
        for (AstNode arg : node.getArguments()) {
            if (stopped) break;
            argValues.add(arg.accept(this));
        }
        currentDepth--;

        FunctionImplementation impl = functionRegistry.get(node.getFunctionName());
        if (impl == null) {
            Value err = Value.error("#NAME? Unknown function: " + node.getFunctionName());
            return recordStep(node, err);
        }

        try {
            Value result = impl.evaluate(argValues, context);
            return recordStep(node, result);
        } catch (EvalException e) {
            Value err = Value.error(e.getMessage());
            trace.addError(e.getMessage());
            return recordStep(node, err);
        }
    }

    @Override
    public Value visitBinaryOp(BinaryOpNode node) {
        currentDepth++;
        Value left = node.getLeft().accept(this);
        Value right = node.getRight().accept(this);
        currentDepth--;

        if (left.isError()) return recordStep(node, left);
        if (right.isError()) return recordStep(node, right);

        Value result = evaluateBinaryOp(node.getOperator(), left, right);
        return recordStep(node, result);
    }

    private Value evaluateBinaryOp(Operator op, Value left, Value right) {
        return switch (op) {
            case PLUS -> Value.number(left.asNumber() + right.asNumber());
            case MINUS -> Value.number(left.asNumber() - right.asNumber());
            case MULTIPLY -> Value.number(left.asNumber() * right.asNumber());
            case DIVIDE -> {
                double divisor = right.asNumber();
                yield divisor == 0 ? Value.error("#DIV/0!") : Value.number(left.asNumber() / divisor);
            }
            case POWER -> Value.number(Math.pow(left.asNumber(), right.asNumber()));
            case CONCAT -> Value.text(left.asText() + right.asText());
            case EQ -> Value.bool(left.toString().equals(right.toString()));
            case NE -> Value.bool(!left.toString().equals(right.toString()));
            case LT -> Value.bool(left.asNumber() < right.asNumber());
            case GT -> Value.bool(left.asNumber() > right.asNumber());
            case LE -> Value.bool(left.asNumber() <= right.asNumber());
            case GE -> Value.bool(left.asNumber() >= right.asNumber());
            case PERCENT -> Value.number(left.asNumber() / 100.0);
        };
    }

    @Override
    public Value visitUnaryOp(UnaryOpNode node) {
        currentDepth++;
        Value operand = node.getOperand().accept(this);
        currentDepth--;

        if (operand.isError()) return recordStep(node, operand);

        Value result = switch (node.getOperator()) {
            case NEGATE -> Value.number(-operand.asNumber());
            case PLUS -> Value.number(operand.asNumber());
            case PERCENT -> Value.number(operand.asNumber() / 100.0);
        };
        return recordStep(node, result);
    }

    @Override
    public Value visitLambda(LambdaNode node) {
        return recordStep(node, Value.text("LAMBDA(...)"));
    }

    @Override
    public Value visitLet(LetNode node) {
        Map<String, Value> bindings = new HashMap<>();
        currentDepth++;
        for (var entry : node.getBindings()) {
            Value val = entry.getValue().accept(this);
            bindings.put(entry.getKey(), val);
        }
        currentDepth--;
        EvalContext childCtx = context.withBindings(bindings);
        // For simplicity, evaluate body in current context with variables
        Value result = node.getBody().accept(this);
        return recordStep(node, result);
    }

    @Override
    public Value visitArrayLiteral(ArrayLiteralNode node) {
        return recordStep(node, Value.text(node.toFormulaString()));
    }

    @Override
    public Value visitNameRef(NameRefNode node) {
        if (context.hasVariable(node.getName())) {
            return recordStep(node, context.getVariable(node.getName()));
        }
        return recordStep(node, Value.text(node.getName()));
    }

    @Override
    public Value visitExternalRef(ExternalRefNode node) {
        if (!node.isResolved()) {
            Value err = Value.error("#REF! " + node.getUnresolvedReason());
            trace.addError(node.getUnresolvedReason());
            return recordStep(node, err);
        }
        currentDepth++;
        Value inner = node.getReference().accept(this);
        currentDepth--;
        return recordStep(node, inner);
    }

    @Override
    public Value visitError(ErrorNode node) {
        return recordStep(node, Value.error(node.getErrorMessage()));
    }

    private Value rawToValue(Object raw) {
        if (raw == null) return Value.empty();
        if (raw instanceof Double d) return Value.number(d);
        if (raw instanceof String s) {
            if (s.startsWith("#")) return Value.error(s);
            return Value.text(s);
        }
        if (raw instanceof Boolean b) return Value.bool(b);
        return Value.text(raw.toString());
    }
}
