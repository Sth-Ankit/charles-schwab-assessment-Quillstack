package com.quillstack.model;

import java.time.OffsetDateTime;

public record LinkUpdate(String title, String status, OffsetDateTime expires_at, Integer version) { }
