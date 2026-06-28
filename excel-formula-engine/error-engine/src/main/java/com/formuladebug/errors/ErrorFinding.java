package com.formuladebug.errors;

public class ErrorFinding {
    private final String ruleId;
    private final String cellAddress;
    private final ErrorLayer layer;
    private final ErrorSeverity severity;
    private final String message;
    private final String suggestion;
    private final String formulaFragment;

    public ErrorFinding(String ruleId, String cellAddress, ErrorLayer layer,
                        ErrorSeverity severity, String message, String suggestion, String formulaFragment) {
        this.ruleId = ruleId;
        this.cellAddress = cellAddress;
        this.layer = layer;
        this.severity = severity;
        this.message = message;
        this.suggestion = suggestion;
        this.formulaFragment = formulaFragment;
    }

    public String getRuleId() { return ruleId; }
    public String getCellAddress() { return cellAddress; }
    public ErrorLayer getLayer() { return layer; }
    public ErrorSeverity getSeverity() { return severity; }
    public String getMessage() { return message; }
    public String getSuggestion() { return suggestion; }
    public String getFormulaFragment() { return formulaFragment; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String ruleId, cellAddress, message, suggestion, formulaFragment;
        private ErrorLayer layer;
        private ErrorSeverity severity;

        public Builder ruleId(String v) { ruleId = v; return this; }
        public Builder cell(String v) { cellAddress = v; return this; }
        public Builder layer(ErrorLayer v) { layer = v; return this; }
        public Builder severity(ErrorSeverity v) { severity = v; return this; }
        public Builder message(String v) { message = v; return this; }
        public Builder suggestion(String v) { suggestion = v; return this; }
        public Builder fragment(String v) { formulaFragment = v; return this; }

        public ErrorFinding build() {
            return new ErrorFinding(ruleId, cellAddress, layer, severity, message, suggestion, formulaFragment);
        }
    }
}
