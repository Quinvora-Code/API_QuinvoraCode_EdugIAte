package com.quinvoracode.iecmcr.submission.dto;

import jakarta.validation.constraints.Size;

public record SubmitRequest(
        @Size(max = 1000)
        String studentNote
) {
}
