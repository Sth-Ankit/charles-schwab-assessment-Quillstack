package com.quillstack.workflow;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class WorkflowDag {
    private WorkflowDag() { }

    public static void validateAcyclic(Map<String, List<String>> graph) {
        Set<String> visiting = new HashSet<>();
        Set<String> visited = new HashSet<>();
        for (String node : graph.keySet()) visit(node, graph, visiting, visited);
    }

    public static Set<String> ready(Map<String, List<String>> graph, Set<String> completed) {
        Set<String> ready = new LinkedHashSet<>();
        for (var entry : graph.entrySet()) {
            if (!completed.contains(entry.getKey()) && completed.containsAll(entry.getValue())) ready.add(entry.getKey());
        }
        return ready;
    }

    private static void visit(String node, Map<String, List<String>> graph, Set<String> visiting, Set<String> visited) {
        if (visited.contains(node)) return;
        if (!visiting.add(node)) throw new IllegalArgumentException("Workflow graph contains a cycle at " + node);
        for (String next : graph.getOrDefault(node, List.of())) visit(next, graph, visiting, visited);
        visiting.remove(node);
        visited.add(node);
    }
}
