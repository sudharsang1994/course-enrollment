package com.assessment.coursewaitlist.dto;

import com.assessment.coursewaitlist.model.DropStatus;

public record DropResponse(
        String courseId,
        String learnerId,
        DropStatus status,
        String message,
        String promotedLearnerId,
        int enrolledCount,
        int capacity,
        int availableSeats
) {
}
