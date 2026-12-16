package com.assessment.coursewaitlist.model;

import java.time.Instant;

public record WaitlistEntry(
        String learnerId,
        long sequence,
        Instant joinedAt
) {
}
