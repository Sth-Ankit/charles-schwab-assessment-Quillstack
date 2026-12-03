package com.quillstack;

import com.quillstack.agent.PromptCatalog;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PromptCatalogTest {
    @Test
    void promptsAreStageSpecificAndEvidenceFocused() {
        String architecture = PromptCatalog.prompt("architecture", "Build a URL shortener", Map.of("system", "url-shortener"));
        String security = PromptCatalog.prompt("security", "Build a URL shortener", Map.of("system", "url-shortener"));

        assertTrue(architecture.contains("software architect"));
        assertTrue(architecture.contains("api_contracts"));
        assertTrue(security.contains("security engineer"));
        assertTrue(security.contains("security_findings"));
    }
}
