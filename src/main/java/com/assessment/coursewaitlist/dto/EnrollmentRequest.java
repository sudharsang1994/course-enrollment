package com.assessment.coursewaitlist.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EnrollmentRequest(
        @NotBlank(message = "learnerId is required.")
        @Size(max = 50, message = "learnerId must be at most 50 characters.")
        @Pattern(regexp = "\\s*[A-Za-z0-9_-]+\\s*", message = "learnerId may contain only letters, numbers, underscores and hyphens.")
        String learnerId,

        @NotNull(message = "prerequisiteCompleted must be true or false.")
        Boolean prerequisiteCompleted
) {
}
