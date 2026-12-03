package com.quillstack.agent;

import java.util.Map;

public interface AgentProvider {
    AgentResult execute(String stage, String requirement, Map<String, Object> context);

    String name();

    record AgentResult(String provider, Map<String, Object> output) { }
}
