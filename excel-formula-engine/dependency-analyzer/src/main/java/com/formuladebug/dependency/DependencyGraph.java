package com.formuladebug.dependency;

import org.jgrapht.Graph;
import org.jgrapht.alg.connectivity.KosarajuStrongConnectivityInspector;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.DefaultEdge;

import java.util.*;
import java.util.stream.Collectors;

public class DependencyGraph {
    private final Map<CellAddress, Set<DependencyEdge>> outEdges = new LinkedHashMap<>();
    private final Map<CellAddress, Set<DependencyEdge>> inEdges = new LinkedHashMap<>();
    private final Set<CellAddress> nodes = new LinkedHashSet<>();

    public void addNode(CellAddress addr) {
        nodes.add(addr);
        outEdges.computeIfAbsent(addr, k -> new LinkedHashSet<>());
        inEdges.computeIfAbsent(addr, k -> new LinkedHashSet<>());
    }

    public void addEdge(DependencyEdge edge) {
        nodes.add(edge.getSource());
        nodes.add(edge.getTarget());
        outEdges.computeIfAbsent(edge.getSource(), k -> new LinkedHashSet<>()).add(edge);
        inEdges.computeIfAbsent(edge.getTarget(), k -> new LinkedHashSet<>()).add(edge);
    }

    public Set<CellAddress> getNodes() { return nodes; }

    public Set<DependencyEdge> getPrecedents(CellAddress cell) {
        return outEdges.getOrDefault(cell, Set.of());
    }

    public Set<DependencyEdge> getDependents(CellAddress cell) {
        return inEdges.getOrDefault(cell, Set.of());
    }

    public List<CellAddress> getPrecedentChain(CellAddress cell, int maxDepth) {
        List<CellAddress> chain = new ArrayList<>();
        collectPrecedents(cell, chain, new HashSet<>(), 0, maxDepth);
        return chain;
    }

    private void collectPrecedents(CellAddress cell, List<CellAddress> result, Set<CellAddress> visited, int depth, int maxDepth) {
        if (depth >= maxDepth || visited.contains(cell)) return;
        visited.add(cell);
        for (DependencyEdge edge : getPrecedents(cell)) {
            result.add(edge.getTarget());
            collectPrecedents(edge.getTarget(), result, visited, depth + 1, maxDepth);
        }
    }

    public List<CellAddress> getDependentChain(CellAddress cell, int maxDepth) {
        List<CellAddress> chain = new ArrayList<>();
        collectDependents(cell, chain, new HashSet<>(), 0, maxDepth);
        return chain;
    }

    private void collectDependents(CellAddress cell, List<CellAddress> result, Set<CellAddress> visited, int depth, int maxDepth) {
        if (depth >= maxDepth || visited.contains(cell)) return;
        visited.add(cell);
        for (DependencyEdge edge : getDependents(cell)) {
            result.add(edge.getSource());
            collectDependents(edge.getSource(), result, visited, depth + 1, maxDepth);
        }
    }

    public List<List<CellAddress>> detectCircularReferences() {
        Graph<CellAddress, DefaultEdge> jGraph = new DefaultDirectedGraph<>(DefaultEdge.class);
        for (CellAddress node : nodes) jGraph.addVertex(node);
        for (var edges : outEdges.values()) {
            for (DependencyEdge e : edges) {
                if (jGraph.containsVertex(e.getSource()) && jGraph.containsVertex(e.getTarget())) {
                    jGraph.addEdge(e.getSource(), e.getTarget());
                }
            }
        }

        var inspector = new KosarajuStrongConnectivityInspector<>(jGraph);
        List<List<CellAddress>> cycles = new ArrayList<>();

        for (Set<CellAddress> scc : inspector.stronglyConnectedSets()) {
            if (scc.size() > 1) {
                // Extract an actual cycle path through this SCC via DFS
                List<CellAddress> cyclePath = extractCyclePath(scc);
                if (!cyclePath.isEmpty()) {
                    cycles.add(cyclePath);
                }
            } else {
                // Check for self-loop
                CellAddress single = scc.iterator().next();
                for (DependencyEdge e : outEdges.getOrDefault(single, Set.of())) {
                    if (e.getTarget().equals(single)) {
                        cycles.add(List.of(single, single));
                        break;
                    }
                }
            }
        }
        return cycles;
    }

    /**
     * Extract a concrete cycle path through a strongly connected component.
     * Returns ordered sequence: [A, B, C, A] showing the exact dependency loop.
     */
    private List<CellAddress> extractCyclePath(Set<CellAddress> scc) {
        if (scc.isEmpty()) return List.of();

        CellAddress start = scc.iterator().next();
        List<CellAddress> path = new ArrayList<>();
        Set<CellAddress> visited = new HashSet<>();

        if (dfsFindCycle(start, start, scc, path, visited, 0)) {
            path.add(0, start); // prepend start
            path.add(start);   // append start to close the cycle
            return path;
        }

        // Fallback: return all SCC members as a group
        List<CellAddress> fallback = new ArrayList<>(scc);
        fallback.add(fallback.get(0));
        return fallback;
    }

    private boolean dfsFindCycle(CellAddress current, CellAddress target,
                                  Set<CellAddress> scc, List<CellAddress> path,
                                  Set<CellAddress> visited, int depth) {
        if (depth > scc.size()) return false;
        visited.add(current);

        for (DependencyEdge edge : outEdges.getOrDefault(current, Set.of())) {
            CellAddress next = edge.getTarget();
            if (!scc.contains(next)) continue;

            if (next.equals(target) && depth > 0) {
                return true; // cycle found back to start
            }

            if (!visited.contains(next)) {
                path.add(next);
                if (dfsFindCycle(next, target, scc, path, visited, depth + 1)) {
                    return true;
                }
                path.remove(path.size() - 1);
            }
        }
        return false;
    }

    /**
     * Detect circular references and return detailed cycle information
     * including the exact node sequence path for each cycle.
     */
    public List<CycleInfo> detectCircularReferencesDetailed() {
        List<List<CellAddress>> rawCycles = detectCircularReferences();
        List<CycleInfo> result = new ArrayList<>();

        for (List<CellAddress> cyclePath : rawCycles) {
            List<String> pathStrings = cyclePath.stream()
                    .map(CellAddress::getFullAddress)
                    .collect(Collectors.toList());

            Set<String> involvedCells = cyclePath.stream()
                    .map(CellAddress::getFullAddress)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            result.add(new CycleInfo(pathStrings, involvedCells));
        }
        return result;
    }

    /**
     * Detailed information about a detected circular reference.
     */
    public static class CycleInfo {
        private final List<String> cyclePath;
        private final Set<String> involvedCells;

        public CycleInfo(List<String> cyclePath, Set<String> involvedCells) {
            this.cyclePath = cyclePath;
            this.involvedCells = involvedCells;
        }

        public List<String> getCyclePath() { return cyclePath; }
        public Set<String> getInvolvedCells() { return involvedCells; }

        public String getPathDescription() {
            return String.join(" -> ", cyclePath);
        }
    }

    public List<CellAddress> getCalculationChain() {
        // Topological sort using Kahn's algorithm
        Map<CellAddress, Integer> inDegree = new HashMap<>();
        for (CellAddress node : nodes) inDegree.put(node, 0);
        for (var edges : outEdges.values()) {
            for (DependencyEdge e : edges) {
                inDegree.merge(e.getTarget(), 1, Integer::sum);
            }
        }

        Queue<CellAddress> queue = new LinkedList<>();
        for (var entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) queue.add(entry.getKey());
        }

        List<CellAddress> sorted = new ArrayList<>();
        while (!queue.isEmpty()) {
            CellAddress cell = queue.poll();
            sorted.add(cell);
            for (DependencyEdge edge : getPrecedents(cell)) {
                int newDegree = inDegree.merge(edge.getTarget(), -1, Integer::sum);
                if (newDegree == 0) queue.add(edge.getTarget());
            }
        }
        return sorted;
    }

    public Map<String, Object> toJsonMap() {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, String>> nodeList = new ArrayList<>();
        for (CellAddress addr : nodes) {
            Map<String, String> nodeMap = new HashMap<>();
            nodeMap.put("id", addr.getFullAddress());
            nodeMap.put("sheet", addr.getSheetName());
            nodeMap.put("cell", addr.getCellRef());
            nodeList.add(nodeMap);
        }
        result.put("nodes", nodeList);

        List<Map<String, Object>> edgeList = new ArrayList<>();
        for (var edges : outEdges.values()) {
            for (DependencyEdge e : edges) {
                Map<String, Object> edgeMap = new HashMap<>();
                edgeMap.put("source", e.getSource().getFullAddress());
                edgeMap.put("target", e.getTarget().getFullAddress());
                edgeMap.put("crossSheet", e.isCrossSheet());
                edgeMap.put("type", e.getReferenceType());
                edgeList.add(edgeMap);
            }
        }
        result.put("edges", edgeList);
        return result;
    }
}
