package com.assessment.coursewaitlist.dto;

public record PrerequisiteUpdateResponse(
        String courseId,
        String learnerId,
        boolean prerequisiteCompleted,
        String promotedLearnerId,
        String message
) {
}
