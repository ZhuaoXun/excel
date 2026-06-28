package com.formuladebug.errors.rules;

import com.formuladebug.errors.*;
import com.formuladebug.evaluator.EvaluationStep;
import com.formuladebug.evaluator.EvaluationTrace;
import com.formuladebug.evaluator.Value;

import java.util.ArrayList;
import java.util.List;

public class DataRules {

    public List<ErrorFinding> check(EvaluationTrace trace, String cellAddress) {
        List<ErrorFinding> findings = new ArrayList<>();

        for (EvaluationStep step : trace.getSteps()) {
            Value result = step.getResult();
            if (result == null || !result.isError()) continue;

            String error = result.getErrorMessage();
            String fragment = step.getSubExpression();

            if (error.contains("#DIV/0!")) {
                findings.add(ErrorFinding.builder()
                        .ruleId("DAT-001").cell(cellAddress).layer(ErrorLayer.DATA)
                        .severity(ErrorSeverity.ERROR)
                        .message("Division by zero in: " + fragment)
                        .suggestion("Wrap with IFERROR() or add IF(denominator<>0, ...) guard")
                        .fragment(fragment).build());
            } else if (error.contains("#REF!")) {
                findings.add(ErrorFinding.builder()
                        .ruleId("DAT-002").cell(cellAddress).layer(ErrorLayer.DATA)
                        .severity(ErrorSeverity.ERROR)
                        .message("Invalid reference in: " + fragment)
                        .suggestion("Check if referenced cells/sheets have been deleted or renamed")
                        .fragment(fragment).build());
            } else if (error.contains("#VALUE!")) {
                findings.add(ErrorFinding.builder()
                        .ruleId("DAT-003").cell(cellAddress).layer(ErrorLayer.DATA)
                        .severity(ErrorSeverity.ERROR)
                        .message("Type mismatch in: " + fragment)
                        .suggestion("Ensure operands are the correct type (number vs text). Use VALUE() or TEXT() to convert.")
                        .fragment(fragment).build());
            } else if (error.contains("#N/A")) {
                findings.add(ErrorFinding.builder()
                        .ruleId("DAT-004").cell(cellAddress).layer(ErrorLayer.DATA)
                        .severity(ErrorSeverity.ERROR)
                        .message("Lookup value not found in: " + fragment)
                        .suggestion("Verify lookup value exists in the search range. Consider using IFERROR or IFNA wrapper.")
                        .fragment(fragment).build());
            } else if (error.contains("#NAME?")) {
                findings.add(ErrorFinding.builder()
                        .ruleId("DAT-003").cell(cellAddress).layer(ErrorLayer.DATA)
                        .severity(ErrorSeverity.ERROR)
                        .message("Unrecognized name in: " + fragment)
                        .suggestion("Check for typos in function or named range names")
                        .fragment(fragment).build());
            } else if (error.contains("#NUM!")) {
                findings.add(ErrorFinding.builder()
                        .ruleId("DAT-005").cell(cellAddress).layer(ErrorLayer.DATA)
                        .severity(ErrorSeverity.ERROR)
                        .message("Numeric overflow or invalid calculation in: " + fragment)
                        .suggestion("Check input values are within valid range for the function")
                        .fragment(fragment).build());
            }
        }

        // Check for hardcoded constants (financial scenario)
        for (EvaluationStep step : trace.getSteps()) {
            if (step.getSubExpression() != null && step.getResult() != null
                    && step.getResult().getType() == Value.Type.NUMBER) {
                String expr = step.getSubExpression();
                // Detect standalone numbers that look like rates
                if (expr.matches("0\\.\\d+") || expr.matches("\\d+\\.\\d+%?")) {
                    double val = step.getResult().asNumber();
                    if (val > 0 && val < 1) {
                        findings.add(ErrorFinding.builder()
                                .ruleId("DAT-010").cell(cellAddress).layer(ErrorLayer.DATA)
                                .severity(ErrorSeverity.INFO)
                                .message("Hardcoded constant " + expr + " may be a rate/percentage")
                                .suggestion("Consider using a named range for maintainability (e.g., TaxRate, InterestRate)")
                                .fragment(expr).build());
                    }
                }
            }
        }

        return findings;
    }
}
