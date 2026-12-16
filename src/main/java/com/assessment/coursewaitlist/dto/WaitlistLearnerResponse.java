package com.assessment.coursewaitlist.dto;

import java.time.Instant;

public record WaitlistLearnerResponse(
        String learnerId,
        int position,
        boolean prerequisiteCompleted,
        Instant joinedAt
) {
}
