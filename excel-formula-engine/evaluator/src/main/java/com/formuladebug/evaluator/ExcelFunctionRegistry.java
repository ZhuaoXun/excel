package com.formuladebug.evaluator;

import com.formuladebug.evaluator.functions.DynamicArrayFunctions;
import com.formuladebug.evaluator.functions.LogicalFunctions;
import com.formuladebug.evaluator.functions.LookupFunctions;
import com.formuladebug.evaluator.functions.MathFunctions;
import com.formuladebug.evaluator.functions.TextFunctions;

import java.util.HashMap;
import java.util.Map;

public class ExcelFunctionRegistry {
    private final Map<String, FunctionImplementation> functions = new HashMap<>();

    public ExcelFunctionRegistry() {
        registerAll();
    }

    private void registerAll() {
        MathFunctions.register(functions);
        LogicalFunctions.register(functions);
        TextFunctions.register(functions);
        LookupFunctions.register(functions);
        DynamicArrayFunctions.register(functions);
    }

    public FunctionImplementation get(String name) {
        return functions.get(name.toUpperCase());
    }

    public boolean has(String name) {
        return functions.containsKey(name.toUpperCase());
    }

    public void register(String name, FunctionImplementation impl) {
        functions.put(name.toUpperCase(), impl);
    }
}
