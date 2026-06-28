package com.formuladebug.evaluator;

import java.util.ArrayList;
import java.util.List;

public class EvaluationTrace {
    private final List<EvaluationStep> steps = new ArrayList<>();
    private Value finalResult;
    private final List<String> errors = new ArrayList<>();

    public void addStep(EvaluationStep step) { steps.add(step); }
    public void setFinalResult(Value result) { this.finalResult = result; }
    public void addError(String error) { errors.add(error); }

    public List<EvaluationStep> getSteps() { return steps; }
    public Value getFinalResult() { return finalResult; }
    public List<String> getErrors() { return errors; }
    public int getStepCount() { return steps.size(); }
    public boolean hasErrors() { return !errors.isEmpty(); }
}
