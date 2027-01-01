package com.davidepinna.extracta.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectDocumentRequest(
        @NotBlank @Size(max = 1000) String reason
) {}
