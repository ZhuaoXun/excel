package com.formuladebug.evaluator;

import com.formuladebug.excel.CellValueResolver;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class EvalContext {
    private final CellValueResolver valueResolver;
    private final String currentSheet;
    private final Set<String> evaluationStack;
    private final Map<String, Value> variableBindings;

    public EvalContext(CellValueResolver valueResolver, String currentSheet) {
        this.valueResolver = valueResolver;
        this.currentSheet = currentSheet;
        this.evaluationStack = new HashSet<>();
        this.variableBindings = new HashMap<>();
    }

    private EvalContext(EvalContext parent, Map<String, Value> additionalBindings) {
        this.valueResolver = parent.valueResolver;
        this.currentSheet = parent.currentSheet;
        this.evaluationStack = parent.evaluationStack;
        this.variableBindings = new HashMap<>(parent.variableBindings);
        this.variableBindings.putAll(additionalBindings);
    }

    public EvalContext withBindings(Map<String, Value> bindings) {
        return new EvalContext(this, bindings);
    }

    public CellValueResolver getValueResolver() { return valueResolver; }
    public String getCurrentSheet() { return currentSheet; }

    public Value getVariable(String name) { return variableBindings.get(name); }
    public boolean hasVariable(String name) { return variableBindings.containsKey(name); }

    public boolean pushCell(String cellId) {
        return evaluationStack.add(cellId);
    }

    public void popCell(String cellId) {
        evaluationStack.remove(cellId);
    }

    public boolean isInStack(String cellId) {
        return evaluationStack.contains(cellId);
    }
}
