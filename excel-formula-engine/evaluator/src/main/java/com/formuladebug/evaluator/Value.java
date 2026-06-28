package com.formuladebug.evaluator;

public class Value {
    public enum Type { NUMBER, TEXT, BOOLEAN, ERROR, ARRAY, EMPTY }

    private final Type type;
    private final Object rawValue;

    private Value(Type type, Object rawValue) {
        this.type = type;
        this.rawValue = rawValue;
    }

    public static Value number(double v) { return new Value(Type.NUMBER, v); }
    public static Value text(String v) { return new Value(Type.TEXT, v); }
    public static Value bool(boolean v) { return new Value(Type.BOOLEAN, v); }
    public static Value error(String v) { return new Value(Type.ERROR, v); }
    public static Value empty() { return new Value(Type.EMPTY, null); }
    public static Value array(Value[][] v) { return new Value(Type.ARRAY, v); }

    public Type getType() { return type; }
    public boolean isError() { return type == Type.ERROR; }

    public double asNumber() {
        if (type == Type.NUMBER) return (double) rawValue;
        if (type == Type.BOOLEAN) return ((Boolean) rawValue) ? 1.0 : 0.0;
        if (type == Type.TEXT) {
            try { return Double.parseDouble((String) rawValue); }
            catch (NumberFormatException e) { throw new EvalException("#VALUE! Cannot convert text to number"); }
        }
        throw new EvalException("#VALUE! Expected number but got " + type);
    }

    public String asText() {
        if (type == Type.TEXT) return (String) rawValue;
        if (type == Type.NUMBER) {
            double d = (double) rawValue;
            return d == (long) d ? String.valueOf((long) d) : String.valueOf(d);
        }
        if (type == Type.BOOLEAN) return (Boolean) rawValue ? "TRUE" : "FALSE";
        if (type == Type.ERROR) return (String) rawValue;
        return "";
    }

    public boolean asBoolean() {
        if (type == Type.BOOLEAN) return (Boolean) rawValue;
        if (type == Type.NUMBER) return (double) rawValue != 0;
        throw new EvalException("#VALUE! Expected boolean");
    }

    public String getErrorMessage() { return type == Type.ERROR ? (String) rawValue : null; }
    public Value[][] asArray() { return (Value[][]) rawValue; }

    @Override
    public String toString() {
        return switch (type) {
            case NUMBER -> {
                double d = (double) rawValue;
                yield d == (long) d ? String.valueOf((long) d) : String.valueOf(d);
            }
            case TEXT -> "\"" + rawValue + "\"";
            case BOOLEAN -> ((Boolean) rawValue) ? "TRUE" : "FALSE";
            case ERROR -> (String) rawValue;
            case EMPTY -> "(empty)";
            case ARRAY -> "(array)";
        };
    }
}
