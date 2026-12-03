package com.quillstack.web;

import com.quillstack.assessment.ArtifactValidator;
import com.quillstack.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/assessment")
public class AssessmentController {
    private final AuthService auth;
    private final ArtifactValidator validator;
    private final Path workspace;

    public AssessmentController(AuthService auth, ArtifactValidator validator,
                                @Value("${quillstack.workspace-path:/workspace}") String workspacePath) {
        this.auth = auth;
        this.validator = validator;
        this.workspace = Path.of(workspacePath);
    }

    @PostMapping("/brownfield")
    Map<String, Object> brownfield(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        auth.actor(request);
        List<String> files = inspectWorkspace();
        String requirement = String.valueOf(body.getOrDefault("requirement", ""));
        List<String> impacted = impactedFiles(files, requirement);
        return Map.of("available", true, "workspace", workspace.toString(), "files_inspected", files.size(),
                "impacted_files", impacted, "limitations", List.of("Bounded to 500 files and four directory levels."));
    }

    @PostMapping("/artifact-quality")
    Map<String, Object> quality(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        auth.actor(request);
        List<Map<String, Object>> files = requestFiles(body.get("files"));
        var result = validator.validate(files);
        return Map.of("passed", result.passed(), "score", result.score(), "findings", result.findings(), "files_checked", result.filesChecked());
    }

    private List<String> inspectWorkspace() {
        List<String> files = new ArrayList<>();
        try (var stream = Files.walk(workspace, 4)) {
            stream.filter(Files::isRegularFile).limit(500).forEach(path -> files.add(workspace.relativize(path).toString()));
        } catch (Exception ignored) { }
        return files;
    }

    private List<String> impactedFiles(List<String> files, String requirement) {
        String normalized = requirement.toLowerCase(Locale.ROOT);
        return files.stream().filter(path -> normalized.contains("link") && path.toLowerCase(Locale.ROOT).contains("link")
                || normalized.contains("workflow") && path.toLowerCase(Locale.ROOT).contains("workflow")).toList();
    }

    private List<Map<String, Object>> requestFiles(Object value) {
        List<Map<String, Object>> files = new ArrayList<>();
        if (!(value instanceof List<?> list)) return files;
        for (Object item : list) {
            if (item instanceof Map<?, ?> raw) {
                Map<String, Object> file = new LinkedHashMap<>();
                raw.forEach((key, fileValue) -> file.put(String.valueOf(key), fileValue));
                files.add(file);
            }
        }
        return files;
    }
}
