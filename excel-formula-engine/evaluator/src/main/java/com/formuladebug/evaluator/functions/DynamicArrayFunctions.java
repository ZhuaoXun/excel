package com.formuladebug.evaluator.functions;

import com.formuladebug.evaluator.FunctionImplementation;
import com.formuladebug.evaluator.Value;

import java.util.*;
import java.util.stream.Collectors;

public class DynamicArrayFunctions {
    public static void register(Map<String, FunctionImplementation> registry) {

        registry.put("FILTER", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value source = args.get(0);
            Value include = args.get(1);
            Value ifEmpty = args.size() > 2 ? args.get(2) : Value.error("#CALC!");

            if (source.getType() != Value.Type.ARRAY || include.getType() != Value.Type.ARRAY) {
                return Value.error("#VALUE!");
            }

            Value[][] srcArr = source.asArray();
            Value[][] incArr = include.asArray();

            List<Value[]> result = new ArrayList<>();
            int rows = Math.min(srcArr.length, incArr.length);
            for (int i = 0; i < rows; i++) {
                boolean shouldInclude = false;
                if (incArr[i].length > 0) {
                    Value v = incArr[i][0];
                    if (v.getType() == Value.Type.BOOLEAN) shouldInclude = v.asBoolean();
                    else if (v.getType() == Value.Type.NUMBER) shouldInclude = v.asNumber() != 0;
                }
                if (shouldInclude) {
                    result.add(srcArr[i]);
                }
            }

            if (result.isEmpty()) return ifEmpty;
            return Value.array(result.toArray(new Value[0][]));
        });

        registry.put("SORT", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            Value source = args.get(0);
            int sortIndex = args.size() > 1 ? (int) args.get(1).asNumber() : 1;
            int sortOrder = args.size() > 2 ? (int) args.get(2).asNumber() : 1;
            // byCol parameter ignored for simplicity

            if (source.getType() != Value.Type.ARRAY) return Value.error("#VALUE!");
            Value[][] srcArr = source.asArray();
            if (srcArr.length == 0) return source;

            int colIdx = sortIndex - 1;
            if (colIdx < 0 || (srcArr[0].length > 0 && colIdx >= srcArr[0].length)) {
                return Value.error("#VALUE!");
            }

            Value[][] sorted = Arrays.copyOf(srcArr, srcArr.length);
            Arrays.sort(sorted, (a, b) -> {
                Value va = colIdx < a.length ? a[colIdx] : Value.empty();
                Value vb = colIdx < b.length ? b[colIdx] : Value.empty();
                int cmp = compareValues(va, vb);
                return sortOrder >= 0 ? cmp : -cmp;
            });

            return Value.array(sorted);
        });

        registry.put("SORTBY", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value source = args.get(0);
            Value byArray = args.get(1);
            int sortOrder = args.size() > 2 ? (int) args.get(2).asNumber() : 1;

            if (source.getType() != Value.Type.ARRAY || byArray.getType() != Value.Type.ARRAY) {
                return Value.error("#VALUE!");
            }

            Value[][] srcArr = source.asArray();
            Value[][] byArr = byArray.asArray();

            Integer[] indices = new Integer[srcArr.length];
            for (int i = 0; i < indices.length; i++) indices[i] = i;

            Arrays.sort(indices, (a, b) -> {
                Value va = a < byArr.length && byArr[a].length > 0 ? byArr[a][0] : Value.empty();
                Value vb = b < byArr.length && byArr[b].length > 0 ? byArr[b][0] : Value.empty();
                int cmp = compareValues(va, vb);
                return sortOrder >= 0 ? cmp : -cmp;
            });

            Value[][] result = new Value[srcArr.length][];
            for (int i = 0; i < indices.length; i++) {
                result[i] = srcArr[indices[i]];
            }
            return Value.array(result);
        });

        registry.put("UNIQUE", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            Value source = args.get(0);
            boolean byCol = args.size() > 1 && args.get(1).asBoolean();
            boolean exactlyOnce = args.size() > 2 && args.get(2).asBoolean();

            if (source.getType() != Value.Type.ARRAY) return Value.error("#VALUE!");
            Value[][] srcArr = source.asArray();

            if (exactlyOnce) {
                // Only values that appear exactly once
                Map<String, Integer> counts = new LinkedHashMap<>();
                Map<String, Value[]> rowMap = new LinkedHashMap<>();
                for (Value[] row : srcArr) {
                    String key = rowKey(row);
                    counts.merge(key, 1, Integer::sum);
                    rowMap.putIfAbsent(key, row);
                }
                List<Value[]> result = new ArrayList<>();
                for (var entry : counts.entrySet()) {
                    if (entry.getValue() == 1) result.add(rowMap.get(entry.getKey()));
                }
                if (result.isEmpty()) return Value.error("#CALC!");
                return Value.array(result.toArray(new Value[0][]));
            } else {
                // Distinct values
                Set<String> seen = new LinkedHashSet<>();
                List<Value[]> result = new ArrayList<>();
                for (Value[] row : srcArr) {
                    String key = rowKey(row);
                    if (seen.add(key)) result.add(row);
                }
                return Value.array(result.toArray(new Value[0][]));
            }
        });

        registry.put("SEQUENCE", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            int rows = (int) args.get(0).asNumber();
            int cols = args.size() > 1 ? (int) args.get(1).asNumber() : 1;
            double start = args.size() > 2 ? args.get(2).asNumber() : 1;
            double step = args.size() > 3 ? args.get(3).asNumber() : 1;

            if (rows <= 0 || cols <= 0) return Value.error("#VALUE!");

            Value[][] result = new Value[rows][cols];
            double current = start;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    result[r][c] = Value.number(current);
                    current += step;
                }
            }
            return Value.array(result);
        });

        registry.put("RANDARRAY", (args, ctx) -> {
            int rows = args.size() > 0 ? (int) args.get(0).asNumber() : 1;
            int cols = args.size() > 1 ? (int) args.get(1).asNumber() : 1;
            double min = args.size() > 2 ? args.get(2).asNumber() : 0;
            double max = args.size() > 3 ? args.get(3).asNumber() : 1;
            boolean wholeNumber = args.size() > 4 && args.get(4).asBoolean();

            if (rows <= 0 || cols <= 0) return Value.error("#VALUE!");

            Random rng = new Random();
            Value[][] result = new Value[rows][cols];
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (wholeNumber) {
                        result[r][c] = Value.number(Math.floor(min + rng.nextDouble() * (max - min + 1)));
                    } else {
                        result[r][c] = Value.number(min + rng.nextDouble() * (max - min));
                    }
                }
            }
            return Value.array(result);
        });

        registry.put("CHOOSECOLS", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value source = args.get(0);
            if (source.getType() != Value.Type.ARRAY) return Value.error("#VALUE!");
            Value[][] srcArr = source.asArray();

            List<Integer> colIndices = new ArrayList<>();
            for (int i = 1; i < args.size(); i++) {
                colIndices.add((int) args.get(i).asNumber() - 1);
            }

            Value[][] result = new Value[srcArr.length][colIndices.size()];
            for (int r = 0; r < srcArr.length; r++) {
                for (int c = 0; c < colIndices.size(); c++) {
                    int idx = colIndices.get(c);
                    result[r][c] = (idx >= 0 && idx < srcArr[r].length) ? srcArr[r][idx] : Value.error("#REF!");
                }
            }
            return Value.array(result);
        });

        registry.put("CHOOSEROWS", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value source = args.get(0);
            if (source.getType() != Value.Type.ARRAY) return Value.error("#VALUE!");
            Value[][] srcArr = source.asArray();

            List<Integer> rowIndices = new ArrayList<>();
            for (int i = 1; i < args.size(); i++) {
                rowIndices.add((int) args.get(i).asNumber() - 1);
            }

            Value[][] result = new Value[rowIndices.size()][];
            for (int r = 0; r < rowIndices.size(); r++) {
                int idx = rowIndices.get(r);
                result[r] = (idx >= 0 && idx < srcArr.length) ? srcArr[idx] : new Value[]{Value.error("#REF!")};
            }
            return Value.array(result);
        });

        registry.put("TOCOL", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            Value source = args.get(0);
            if (source.getType() != Value.Type.ARRAY) return Value.array(new Value[][]{{source}});

            Value[][] srcArr = source.asArray();
            List<Value> flat = new ArrayList<>();
            for (Value[] row : srcArr) {
                for (Value cell : row) flat.add(cell);
            }
            Value[][] result = new Value[flat.size()][1];
            for (int i = 0; i < flat.size(); i++) result[i][0] = flat.get(i);
            return Value.array(result);
        });

        registry.put("TOROW", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            Value source = args.get(0);
            if (source.getType() != Value.Type.ARRAY) return Value.array(new Value[][]{{source}});

            Value[][] srcArr = source.asArray();
            List<Value> flat = new ArrayList<>();
            for (Value[] row : srcArr) {
                for (Value cell : row) flat.add(cell);
            }
            Value[][] result = new Value[1][flat.size()];
            for (int i = 0; i < flat.size(); i++) result[0][i] = flat.get(i);
            return Value.array(result);
        });

        registry.put("WRAPROWS", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value source = args.get(0);
            int wrapCount = (int) args.get(1).asNumber();
            Value padWith = args.size() > 2 ? args.get(2) : Value.error("#N/A");

            if (wrapCount <= 0) return Value.error("#VALUE!");
            if (source.getType() != Value.Type.ARRAY) return Value.array(new Value[][]{{source}});

            Value[][] srcArr = source.asArray();
            List<Value> flat = new ArrayList<>();
            for (Value[] row : srcArr) for (Value cell : row) flat.add(cell);

            int totalRows = (int) Math.ceil((double) flat.size() / wrapCount);
            Value[][] result = new Value[totalRows][wrapCount];
            for (int r = 0; r < totalRows; r++) {
                for (int c = 0; c < wrapCount; c++) {
                    int idx = r * wrapCount + c;
                    result[r][c] = idx < flat.size() ? flat.get(idx) : padWith;
                }
            }
            return Value.array(result);
        });

        registry.put("WRAPCOLS", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value source = args.get(0);
            int wrapCount = (int) args.get(1).asNumber();
            Value padWith = args.size() > 2 ? args.get(2) : Value.error("#N/A");

            if (wrapCount <= 0) return Value.error("#VALUE!");
            if (source.getType() != Value.Type.ARRAY) return Value.array(new Value[][]{{source}});

            Value[][] srcArr = source.asArray();
            List<Value> flat = new ArrayList<>();
            for (Value[] row : srcArr) for (Value cell : row) flat.add(cell);

            int totalCols = (int) Math.ceil((double) flat.size() / wrapCount);
            Value[][] result = new Value[wrapCount][totalCols];
            for (int c = 0; c < totalCols; c++) {
                for (int r = 0; r < wrapCount; r++) {
                    int idx = c * wrapCount + r;
                    result[r][c] = idx < flat.size() ? flat.get(idx) : padWith;
                }
            }
            return Value.array(result);
        });

        registry.put("TAKE", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value source = args.get(0);
            int rowCount = (int) args.get(1).asNumber();

            if (source.getType() != Value.Type.ARRAY) return source;
            Value[][] srcArr = source.asArray();

            int takeRows = Math.abs(rowCount);
            if (takeRows > srcArr.length) return Value.error("#CALC!");

            Value[][] result;
            if (rowCount > 0) {
                result = Arrays.copyOfRange(srcArr, 0, takeRows);
            } else {
                result = Arrays.copyOfRange(srcArr, srcArr.length - takeRows, srcArr.length);
            }
            return Value.array(result);
        });

        registry.put("DROP", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value source = args.get(0);
            int rowCount = (int) args.get(1).asNumber();

            if (source.getType() != Value.Type.ARRAY) return Value.error("#CALC!");
            Value[][] srcArr = source.asArray();

            int dropRows = Math.abs(rowCount);
            if (dropRows >= srcArr.length) return Value.error("#CALC!");

            Value[][] result;
            if (rowCount > 0) {
                result = Arrays.copyOfRange(srcArr, dropRows, srcArr.length);
            } else {
                result = Arrays.copyOfRange(srcArr, 0, srcArr.length - dropRows);
            }
            return Value.array(result);
        });

        registry.put("EXPAND", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value source = args.get(0);
            int newRows = (int) args.get(1).asNumber();
            int newCols = args.size() > 2 ? (int) args.get(2).asNumber() : -1;
            Value padWith = args.size() > 3 ? args.get(3) : Value.error("#N/A");

            if (source.getType() != Value.Type.ARRAY) {
                Value[][] result = new Value[newRows][Math.max(newCols, 1)];
                result[0][0] = source;
                for (int r = 0; r < newRows; r++)
                    for (int c = 0; c < result[0].length; c++)
                        if (result[r][c] == null) result[r][c] = padWith;
                return Value.array(result);
            }

            Value[][] srcArr = source.asArray();
            int srcCols = srcArr.length > 0 ? srcArr[0].length : 0;
            if (newCols < 0) newCols = srcCols;

            Value[][] result = new Value[newRows][newCols];
            for (int r = 0; r < newRows; r++) {
                for (int c = 0; c < newCols; c++) {
                    if (r < srcArr.length && c < srcArr[r].length) {
                        result[r][c] = srcArr[r][c];
                    } else {
                        result[r][c] = padWith;
                    }
                }
            }
            return Value.array(result);
        });

        // Enhanced XLOOKUP with search_mode and match_mode
        registry.put("XLOOKUP", (args, ctx) -> {
            if (args.size() < 3) return Value.error("#VALUE!");
            Value lookupValue = args.get(0);
            Value lookupArray = args.get(1);
            Value returnArray = args.get(2);
            Value notFound = args.size() > 3 ? args.get(3) : Value.error("#N/A");
            int matchMode = args.size() > 4 ? (int) args.get(4).asNumber() : 0;
            int searchMode = args.size() > 5 ? (int) args.get(5).asNumber() : 1;

            if (lookupArray.getType() != Value.Type.ARRAY) return notFound;
            Value[][] lookup = lookupArray.asArray();
            Value[][] returns = returnArray.getType() == Value.Type.ARRAY ?
                    returnArray.asArray() : new Value[][]{{returnArray}};

            int startIdx = searchMode > 0 ? 0 : lookup.length - 1;
            int endIdx = searchMode > 0 ? lookup.length : -1;
            int step = searchMode > 0 ? 1 : -1;

            for (int i = startIdx; i != endIdx; i += step) {
                if (i < 0 || i >= lookup.length) break;
                if (lookup[i].length == 0) continue;

                boolean matched = false;
                Value candidate = lookup[i][0];

                switch (matchMode) {
                    case 0 -> matched = lookupValue.toString().equals(candidate.toString());
                    case -1 -> matched = compareValues(candidate, lookupValue) <= 0;
                    case 1 -> matched = compareValues(candidate, lookupValue) >= 0;
                    case 2 -> {
                        // Wildcard match
                        String pattern = lookupValue.asText().replace("*", ".*").replace("?", ".");
                        matched = candidate.asText().matches("(?i)" + pattern);
                    }
                }

                if (matched) {
                    if (i < returns.length && returns[i].length > 0) {
                        if (returns[i].length == 1) return returns[i][0];
                        return Value.array(new Value[][]{returns[i]});
                    }
                }
            }
            return notFound;
        });

        registry.put("XMATCH", (args, ctx) -> {
            if (args.size() < 2) return Value.error("#VALUE!");
            Value lookupValue = args.get(0);
            Value lookupArray = args.get(1);
            int matchMode = args.size() > 2 ? (int) args.get(2).asNumber() : 0;
            int searchMode = args.size() > 3 ? (int) args.get(3).asNumber() : 1;

            if (lookupArray.getType() != Value.Type.ARRAY) return Value.error("#N/A");
            Value[][] lookup = lookupArray.asArray();

            int startIdx = searchMode > 0 ? 0 : lookup.length - 1;
            int endIdx = searchMode > 0 ? lookup.length : -1;
            int step = searchMode > 0 ? 1 : -1;

            for (int i = startIdx; i != endIdx; i += step) {
                if (lookup[i].length == 0) continue;
                Value candidate = lookup[i][0];
                boolean matched = switch (matchMode) {
                    case 0 -> lookupValue.toString().equals(candidate.toString());
                    case -1 -> compareValues(candidate, lookupValue) <= 0;
                    case 1 -> compareValues(candidate, lookupValue) >= 0;
                    default -> false;
                };
                if (matched) return Value.number(i + 1);
            }
            return Value.error("#N/A");
        });

        registry.put("HSTACK", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            int maxRows = 0;
            int totalCols = 0;
            List<Value[][]> arrays = new ArrayList<>();

            for (Value arg : args) {
                if (arg.getType() == Value.Type.ARRAY) {
                    Value[][] arr = arg.asArray();
                    arrays.add(arr);
                    maxRows = Math.max(maxRows, arr.length);
                    totalCols += arr.length > 0 ? arr[0].length : 0;
                } else {
                    arrays.add(new Value[][]{{arg}});
                    maxRows = Math.max(maxRows, 1);
                    totalCols += 1;
                }
            }

            Value[][] result = new Value[maxRows][totalCols];
            int colOffset = 0;
            for (Value[][] arr : arrays) {
                int arrCols = arr.length > 0 ? arr[0].length : 0;
                for (int r = 0; r < maxRows; r++) {
                    for (int c = 0; c < arrCols; c++) {
                        result[r][colOffset + c] = (r < arr.length && c < arr[r].length) ?
                                arr[r][c] : Value.error("#N/A");
                    }
                }
                colOffset += arrCols;
            }
            return Value.array(result);
        });

        registry.put("VSTACK", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            int maxCols = 0;
            int totalRows = 0;
            List<Value[][]> arrays = new ArrayList<>();

            for (Value arg : args) {
                if (arg.getType() == Value.Type.ARRAY) {
                    Value[][] arr = arg.asArray();
                    arrays.add(arr);
                    maxCols = Math.max(maxCols, arr.length > 0 ? arr[0].length : 0);
                    totalRows += arr.length;
                } else {
                    arrays.add(new Value[][]{{arg}});
                    maxCols = Math.max(maxCols, 1);
                    totalRows += 1;
                }
            }

            Value[][] result = new Value[totalRows][maxCols];
            int rowOffset = 0;
            for (Value[][] arr : arrays) {
                for (int r = 0; r < arr.length; r++) {
                    for (int c = 0; c < maxCols; c++) {
                        result[rowOffset + r][c] = (c < arr[r].length) ?
                                arr[r][c] : Value.error("#N/A");
                    }
                }
                rowOffset += arr.length;
            }
            return Value.array(result);
        });

        registry.put("MAP", (args, ctx) -> {
            // MAP requires lambda evaluation - simplified placeholder
            if (args.size() < 2) return Value.error("#VALUE!");
            return args.get(0);
        });

        registry.put("REDUCE", (args, ctx) -> {
            // REDUCE requires lambda evaluation - simplified placeholder
            if (args.size() < 3) return Value.error("#VALUE!");
            return args.get(0);
        });

        registry.put("SCAN", (args, ctx) -> {
            if (args.size() < 3) return Value.error("#VALUE!");
            return args.get(1);
        });

        registry.put("MAKEARRAY", (args, ctx) -> {
            if (args.size() < 3) return Value.error("#VALUE!");
            int rows = (int) args.get(0).asNumber();
            int cols = (int) args.get(1).asNumber();
            Value[][] result = new Value[rows][cols];
            for (int r = 0; r < rows; r++)
                for (int c = 0; c < cols; c++)
                    result[r][c] = Value.number(0);
            return Value.array(result);
        });

        registry.put("TRANSPOSE", (args, ctx) -> {
            if (args.isEmpty()) return Value.error("#VALUE!");
            Value source = args.get(0);
            if (source.getType() != Value.Type.ARRAY) return Value.array(new Value[][]{{source}});

            Value[][] srcArr = source.asArray();
            if (srcArr.length == 0) return source;
            int rows = srcArr.length;
            int cols = srcArr[0].length;

            Value[][] result = new Value[cols][rows];
            for (int r = 0; r < rows; r++)
                for (int c = 0; c < cols; c++)
                    result[c][r] = srcArr[r][c];
            return Value.array(result);
        });
    }

    private static int compareValues(Value a, Value b) {
        if (a.getType() == Value.Type.NUMBER && b.getType() == Value.Type.NUMBER) {
            return Double.compare(a.asNumber(), b.asNumber());
        }
        return a.toString().compareTo(b.toString());
    }

    private static String rowKey(Value[] row) {
        StringBuilder sb = new StringBuilder();
        for (Value v : row) sb.append(v.toString()).append("|");
        return sb.toString();
    }
}
