package com.formuladebug.evaluator;

public class EvaluationStep {
    private final String nodeId;
    private final String subExpression;
    private final Value result;
    private final int depth;
    private final long elapsedNanos;

    public EvaluationStep(String nodeId, String subExpression, Value result, int depth, long elapsedNanos) {
        this.nodeId = nodeId;
        this.subExpression = subExpression;
        this.result = result;
        this.depth = depth;
        this.elapsedNanos = elapsedNanos;
    }

    public String getNodeId() { return nodeId; }
    public String getSubExpression() { return subExpression; }
    public Value getResult() { return result; }
    public int getDepth() { return depth; }
    public long getElapsedNanos() { return elapsedNanos; }
}
