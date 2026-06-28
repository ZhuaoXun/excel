package com.formuladebug.evaluator.functions;

import com.formuladebug.evaluator.FunctionImplementation;
import com.formuladebug.evaluator.Value;

import java.util.Map;

public class LogicalFunctions {
    public static void register(Map<String, FunctionImplementation> registry) {
        registry.put("IF", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value condition = args.get(0);
            if (condition.isError()) return condition;
            boolean test = condition.asBoolean();
            if (test) return args.get(1);
            return args.size() > 2 ? args.get(2) : Value.bool(false);
        });

        registry.put("AND", (args, ctx) -> {
            for (Value arg : args) {
                if (arg.isError()) return arg;
                if (!arg.asBoolean()) return Value.bool(false);
            }
            return Value.bool(true);
        });

        registry.put("OR", (args, ctx) -> {
            for (Value arg : args) {
                if (arg.isError()) return arg;
                if (arg.asBoolean()) return Value.bool(true);
            }
            return Value.bool(false);
        });

        registry.put("NOT", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            Value arg = args.get(0);
            if (arg.isError()) return arg;
            return Value.bool(!arg.asBoolean());
        });

        registry.put("IFERROR", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value val = args.get(0);
            return val.isError() ? args.get(1) : val;
        });

        registry.put("IFNA", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value val = args.get(0);
            if (val.isError() && "#N/A".equals(val.getErrorMessage())) return args.get(1);
            return val;
        });

        registry.put("IFS", (args, ctx) -> {
            for (int i = 0; i < args.size() - 1; i += 2) {
                Value condition = args.get(i);
                if (condition.isError()) return condition;
                if (condition.asBoolean()) return args.get(i + 1);
            }
            return Value.error("#N/A");
        });

        registry.put("SWITCH", (args, ctx) -> {
            if (args.size() < 3) return Value.error("#VALUE!");
            Value expr = args.get(0);
            for (int i = 1; i < args.size() - 1; i += 2) {
                if (expr.toString().equals(args.get(i).toString())) {
                    return args.get(i + 1);
                }
            }
            // Last odd argument is default
            if (args.size() % 2 == 0) return args.get(args.size() - 1);
            return Value.error("#N/A");
        });

        registry.put("TRUE", (args, ctx) -> Value.bool(true));
        registry.put("FALSE", (args, ctx) -> Value.bool(false));
    }
}
