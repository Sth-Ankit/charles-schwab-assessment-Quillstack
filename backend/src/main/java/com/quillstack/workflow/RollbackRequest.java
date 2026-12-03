package com.quillstack.workflow;

public record RollbackRequest(String checkpoint_id, String reason) { }
