package com.quillstack.workflow;

import java.util.Set;

public final class WorkflowStateMachine {
    private WorkflowStateMachine() {
    }

    public static boolean allowed(String from, String to) {
        return switch (from) {
            case "PENDING" -> Set.of("RUNNING", "CANCELLED").contains(to);
            case "RUNNING" -> Set.of("WAITING_APPROVAL", "COMPLETED", "SAFE_STOPPED", "CANCELLED").contains(to);
            case "WAITING_APPROVAL" -> Set.of("PENDING", "SAFE_STOPPED", "CANCELLED").contains(to);
            case "SAFE_STOPPED" -> Set.of("PENDING", "CANCELLED").contains(to);
            default -> false;
        };
    }
}
