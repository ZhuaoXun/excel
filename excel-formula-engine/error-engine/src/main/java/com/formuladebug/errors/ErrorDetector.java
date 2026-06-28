package com.formuladebug.errors;

import com.formuladebug.ast.node.AstNode;
import com.formuladebug.dependency.DependencyGraph;
import com.formuladebug.errors.rules.DataRules;
import com.formuladebug.errors.rules.LogicRules;
import com.formuladebug.errors.rules.SyntaxRules;
import com.formuladebug.evaluator.EvaluationTrace;

import java.util.ArrayList;
import java.util.List;

public class ErrorDetector {
    private final SyntaxRules syntaxRules = new SyntaxRules();
    private final LogicRules logicRules = new LogicRules();
    private final DataRules dataRules = new DataRules();

    public List<ErrorFinding> analyze(AstNode ast, String cellAddress,
                                      DependencyGraph graph, EvaluationTrace trace) {
        List<ErrorFinding> allFindings = new ArrayList<>();

        // Layer 1: Syntax
        allFindings.addAll(syntaxRules.check(ast, cellAddress));

        // Layer 2: Logic
        allFindings.addAll(logicRules.check(ast, cellAddress, graph));

        // Layer 3: Data (requires evaluation trace)
        if (trace != null) {
            allFindings.addAll(dataRules.check(trace, cellAddress));
        }

        return allFindings;
    }

    public List<ErrorFinding> analyzeSyntaxOnly(AstNode ast, String cellAddress) {
        return syntaxRules.check(ast, cellAddress);
    }

    public List<ErrorFinding> analyzeLogicOnly(AstNode ast, String cellAddress, DependencyGraph graph) {
        return logicRules.check(ast, cellAddress, graph);
    }

    public List<ErrorFinding> analyzeDataOnly(EvaluationTrace trace, String cellAddress) {
        return dataRules.check(trace, cellAddress);
    }
}
