package com.formuladebug.evaluator.functions;

import com.formuladebug.evaluator.FunctionImplementation;
import com.formuladebug.evaluator.Value;

import java.util.Map;

public class LookupFunctions {
    public static void register(Map<String, FunctionImplementation> registry) {
        registry.put("INDEX", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value arrayVal = args.get(0);
            int rowNum = (int) args.get(1).asNumber();
            int colNum = args.size() > 2 ? (int) args.get(2).asNumber() : 1;

            if (arrayVal.getType() == Value.Type.ARRAY) {
                Value[][] arr = arrayVal.asArray();
                if (rowNum < 1 || rowNum > arr.length) return Value.error("#REF!");
                if (colNum < 1 || colNum > arr[0].length) return Value.error("#REF!");
                return arr[rowNum - 1][colNum - 1];
            }
            return arrayVal;
        });

        registry.put("MATCH", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value lookupValue = args.get(0);
            Value lookupArray = args.get(1);
            int matchType = args.size() > 2 ? (int) args.get(2).asNumber() : 1;

            if (lookupArray.getType() == Value.Type.ARRAY) {
                Value[][] arr = lookupArray.asArray();
                for (int i = 0; i < arr.length; i++) {
                    if (arr[i].length > 0 && valuesMatch(lookupValue, arr[i][0], matchType)) {
                        return Value.number(i + 1);
                    }
                }
            }
            return Value.error("#N/A");
        });

        registry.put("VLOOKUP", (args, ctx) -> {
            if (args.size() < 3) return Value.error("#VALUE!");
            Value lookupValue = args.get(0);
            Value tableArray = args.get(1);
            int colIndex = (int) args.get(2).asNumber();
            boolean exactMatch = args.size() > 3 && !args.get(3).asBoolean();

            if (tableArray.getType() != Value.Type.ARRAY) return Value.error("#N/A");
            Value[][] table = tableArray.asArray();

            for (Value[] row : table) {
                if (row.length >= colIndex) {
                    boolean matches = exactMatch ?
                            lookupValue.toString().equals(row[0].toString()) :
                            compareValues(lookupValue, row[0]) >= 0;
                    if (matches) return row[colIndex - 1];
                }
            }
            return Value.error("#N/A");
        });

        registry.put("HLOOKUP", (args, ctx) -> {
            if (args.size() < 3) return Value.error("#VALUE!");
            Value lookupValue = args.get(0);
            Value tableArray = args.get(1);
            int rowIndex = (int) args.get(2).asNumber();

            if (tableArray.getType() != Value.Type.ARRAY) return Value.error("#N/A");
            Value[][] table = tableArray.asArray();
            if (table.length < rowIndex) return Value.error("#REF!");

            for (int col = 0; col < table[0].length; col++) {
                if (lookupValue.toString().equals(table[0][col].toString())) {
                    return table[rowIndex - 1][col];
                }
            }
            return Value.error("#N/A");
        });

        registry.put("OFFSET", (args, ctx) -> {
            // Simplified - returns the value description
            return Value.text("OFFSET(...)");
        });

        registry.put("INDIRECT", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#REF!");
            return Value.text("@" + args.get(0).asText());
        });

        registry.put("ROW", (args, ctx) -> Value.number(1));
        registry.put("COLUMN", (args, ctx) -> Value.number(1));
        registry.put("ROWS", (args, ctx) -> Value.number(1));
        registry.put("COLUMNS", (args, ctx) -> Value.number(1));
    }

    private static boolean valuesMatch(Value lookup, Value candidate, int matchType) {
        if (matchType == 0) return lookup.toString().equals(candidate.toString());
        return compareValues(lookup, candidate) == 0;
    }

    private static int compareValues(Value a, Value b) {
        if (a.getType() == Value.Type.NUMBER && b.getType() == Value.Type.NUMBER) {
            return Double.compare(a.asNumber(), b.asNumber());
        }
        return a.toString().compareTo(b.toString());
    }
}
