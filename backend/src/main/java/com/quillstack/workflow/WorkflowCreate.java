package com.quillstack.workflow;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WorkflowCreate(
        @NotBlank @Size(min = 10, max = 10000) String requirement,
        String scenario,
        String risk_level
) { }
