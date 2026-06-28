package com.formuladebug.evaluator.functions;

import com.formuladebug.evaluator.FunctionImplementation;
import com.formuladebug.evaluator.Value;

import java.util.Map;

public class TextFunctions {
    public static void register(Map<String, FunctionImplementation> registry) {
        registry.put("CONCATENATE", (args, ctx) -> {
            StringBuilder sb = new StringBuilder();
            for (Value arg : args) {
                if (arg.isError()) return arg;
                sb.append(arg.asText());
            }
            return Value.text(sb.toString());
        });

        registry.put("CONCAT", (args, ctx) -> {
            StringBuilder sb = new StringBuilder();
            for (Value arg : args) {
                if (arg.isError()) return arg;
                sb.append(arg.asText());
            }
            return Value.text(sb.toString());
        });

        registry.put("LEFT", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            String text = args.get(0).asText();
            int n = args.size() > 1 ? (int) args.get(1).asNumber() : 1;
            if (n < 0) return Value.error("#VALUE!");
            return Value.text(text.substring(0, Math.min(n, text.length())));
        });

        registry.put("RIGHT", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            String text = args.get(0).asText();
            int n = args.size() > 1 ? (int) args.get(1).asNumber() : 1;
            if (n < 0) return Value.error("#VALUE!");
            return Value.text(text.substring(Math.max(0, text.length() - n)));
        });

        registry.put("MID", (args, ctx) -> {
            if (args.size() < 3) return Value.error("#VALUE!");
            String text = args.get(0).asText();
            int start = (int) args.get(1).asNumber() - 1;
            int len = (int) args.get(2).asNumber();
            if (start < 0 || len < 0) return Value.error("#VALUE!");
            return Value.text(text.substring(Math.min(start, text.length()),
                    Math.min(start + len, text.length())));
        });

        registry.put("LEN", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            return Value.number(args.get(0).asText().length());
        });

        registry.put("TRIM", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            return Value.text(args.get(0).asText().trim());
        });

        registry.put("UPPER", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            return Value.text(args.get(0).asText().toUpperCase());
        });

        registry.put("LOWER", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            return Value.text(args.get(0).asText().toLowerCase());
        });

        registry.put("TEXT", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            return Value.text(String.valueOf(args.get(0).asNumber()));
        });

        registry.put("VALUE", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            try {
                return Value.number(Double.parseDouble(args.get(0).asText()));
            } catch (NumberFormatException e) {
                return Value.error("#VALUE!");
            }
        });

        registry.put("FIND", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            String find = args.get(0).asText();
            String within = args.get(1).asText();
            int start = args.size() > 2 ? (int) args.get(2).asNumber() - 1 : 0;
            int pos = within.indexOf(find, start);
            return pos >= 0 ? Value.number(pos + 1) : Value.error("#VALUE!");
        });

        registry.put("SUBSTITUTE", (args, ctx) -> {
            if (args.size() < 3) return Value.error("#VALUE!");
            String text = args.get(0).asText();
            String oldText = args.get(1).asText();
            String newText = args.get(2).asText();
            return Value.text(text.replace(oldText, newText));
        });
    }
}
