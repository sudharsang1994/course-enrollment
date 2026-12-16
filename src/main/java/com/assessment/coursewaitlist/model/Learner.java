package com.assessment.coursewaitlist.model;

public record Learner(
        String learnerId,
        boolean prerequisiteCompleted
) {
}
