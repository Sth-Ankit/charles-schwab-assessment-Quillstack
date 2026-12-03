package com.quillstack.model;

import jakarta.validation.constraints.NotBlank;

import java.time.OffsetDateTime;

public record LinkCreate(
        @NotBlank String target_url,
        String custom_alias,
        String title,
        OffsetDateTime expires_at,
        Integer redirect_type
) { }
