package com.assessment.coursewaitlist.dto;

import jakarta.validation.constraints.NotNull;

public record PrerequisiteUpdateRequest(
        @NotNull(message = "prerequisiteCompleted must be true or false.")
        Boolean prerequisiteCompleted
) {
}
