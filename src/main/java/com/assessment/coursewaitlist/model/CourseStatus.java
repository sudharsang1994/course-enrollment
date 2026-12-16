package com.assessment.coursewaitlist.model;

public record CourseStatus(
        String courseId,
        String courseName,
        int capacity,
        int enrolledCount,
        int availableSeats,
        int waitlistCount
) {
}
