package com.formuladebug.evaluator.functions;

import com.formuladebug.evaluator.FunctionImplementation;
import com.formuladebug.evaluator.Value;

import java.util.Map;

public class MathFunctions {
    public static void register(Map<String, FunctionImplementation> registry) {
        registry.put("SUM", (args, ctx) -> {
            double sum = 0;
            for (Value arg : args) {
                if (arg.isError()) return arg;
                if (arg.getType() == Value.Type.ARRAY) {
                    for (Value[] row : arg.asArray())
                        for (Value cell : row)
                            if (cell.getType() == Value.Type.NUMBER) sum += cell.asNumber();
                } else if (arg.getType() != Value.Type.EMPTY && arg.getType() != Value.Type.TEXT) {
                    sum += arg.asNumber();
                }
            }
            return Value.number(sum);
        });

        registry.put("AVERAGE", (args, ctx) -> {
            double sum = 0; int count = 0;
            for (Value arg : args) {
                if (arg.isError()) return arg;
                if (arg.getType() == Value.Type.NUMBER) { sum += arg.asNumber(); count++; }
            }
            return count > 0 ? Value.number(sum / count) : Value.error("#DIV/0!");
        });

        registry.put("MIN", (args, ctx) -> {
            double min = Double.MAX_VALUE;
            for (Value arg : args) {
                if (arg.isError()) return arg;
                if (arg.getType() == Value.Type.NUMBER) min = Math.min(min, arg.asNumber());
            }
            return Value.number(min == Double.MAX_VALUE ? 0 : min);
        });

        registry.put("MAX", (args, ctx) -> {
            double max = -Double.MAX_VALUE;
            for (Value arg : args) {
                if (arg.isError()) return arg;
                if (arg.getType() == Value.Type.NUMBER) max = Math.max(max, arg.asNumber());
            }
            return Value.number(max == -Double.MAX_VALUE ? 0 : max);
        });

        registry.put("ABS", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            return Value.number(Math.abs(args.get(0).asNumber()));
        });

        registry.put("ROUND", (args, ctx) -> {
            if (args.size() < 1) return Value.error("#VALUE!");
            double num = args.get(0).asNumber();
            int digits = args.size() > 1 ? (int) args.get(1).asNumber() : 0;
            double factor = Math.pow(10, digits);
            return Value.number(Math.round(num * factor) / factor);
        });

        registry.put("INT", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            return Value.number(Math.floor(args.get(0).asNumber()));
        });

        registry.put("MOD", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            double num = args.get(0).asNumber();
            double divisor = args.get(1).asNumber();
            if (divisor == 0) return Value.error("#DIV/0!");
            return Value.number(num - divisor * Math.floor(num / divisor));
        });

        registry.put("POWER", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            return Value.number(Math.pow(args.get(0).asNumber(), args.get(1).asNumber()));
        });

        registry.put("SQRT", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            double v = args.get(0).asNumber();
            if (v < 0) return Value.error("#NUM!");
            return Value.number(Math.sqrt(v));
        });

        registry.put("COUNT", (args, ctx) -> {
            int count = 0;
            for (Value arg : args) {
                if (arg.getType() == Value.Type.NUMBER) count++;
            }
            return Value.number(count);
        });

        registry.put("COUNTA", (args, ctx) -> {
            int count = 0;
            for (Value arg : args) {
                if (arg.getType() != Value.Type.EMPTY) count++;
            }
            return Value.number(count);
        });
    }
}
