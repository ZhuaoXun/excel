package com.formuladebug.evaluator;

import java.util.List;

@FunctionalInterface
public interface FunctionImplementation {
    Value evaluate(List<Value> args, EvalContext context);
}
