package com.assessment.coursewaitlist.exception;

public class CourseNotFoundException extends RuntimeException {
    public CourseNotFoundException(String courseId) {
        super("Course offering '" + courseId + "' was not found.");
    }
}
