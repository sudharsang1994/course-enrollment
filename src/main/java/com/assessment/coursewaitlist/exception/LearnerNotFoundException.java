package com.assessment.coursewaitlist.exception;

public class LearnerNotFoundException extends RuntimeException {
    public LearnerNotFoundException(String learnerId) {
        super("Learner '" + learnerId + "' is not known to this course service.");
    }
}
