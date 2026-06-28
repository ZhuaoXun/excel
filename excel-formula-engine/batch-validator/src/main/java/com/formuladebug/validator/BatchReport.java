package com.formuladebug.validator;

import com.formuladebug.errors.ErrorFinding;

import java.util.List;
import java.util.Map;

public class BatchReport {
    private int totalFormulas;
    private int errorCount;
    private int warningCount;
    private int infoCount;
    private List<ErrorFinding> findings;
    private List<DuplicateGroup> duplicateGroups;
    private Map<String, Integer> heatmapData;

    public int getTotalFormulas() { return totalFormulas; }
    public void setTotalFormulas(int v) { totalFormulas = v; }
    public int getErrorCount() { return errorCount; }
    public void setErrorCount(int v) { errorCount = v; }
    public int getWarningCount() { return warningCount; }
    public void setWarningCount(int v) { warningCount = v; }
    public int getInfoCount() { return infoCount; }
    public void setInfoCount(int v) { infoCount = v; }
    public List<ErrorFinding> getFindings() { return findings; }
    public void setFindings(List<ErrorFinding> v) { findings = v; }
    public List<DuplicateGroup> getDuplicateGroups() { return duplicateGroups; }
    public void setDuplicateGroups(List<DuplicateGroup> v) { duplicateGroups = v; }
    public Map<String, Integer> getHeatmapData() { return heatmapData; }
    public void setHeatmapData(Map<String, Integer> v) { heatmapData = v; }

    public static class DuplicateGroup {
        private final String normalizedFormula;
        private final List<String> cellAddresses;

        public DuplicateGroup(String normalizedFormula, List<String> cellAddresses) {
            this.normalizedFormula = normalizedFormula;
            this.cellAddresses = cellAddresses;
        }

        public String getNormalizedFormula() { return normalizedFormula; }
        public List<String> getCellAddresses() { return cellAddresses; }
    }
}
