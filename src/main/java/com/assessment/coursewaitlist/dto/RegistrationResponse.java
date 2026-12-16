package com.assessment.coursewaitlist.dto;

import com.assessment.coursewaitlist.model.RegistrationStatus;

public record RegistrationResponse(
        String courseId,
        String learnerId,
        RegistrationStatus status,
        String message,
        int enrolledCount,
        int capacity,
        Integer waitlistPosition
) {
}
