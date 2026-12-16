package com.assessment.coursewaitlist.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CourseProperties {

    private final String courseId;
    private final String courseName;
    private final int capacity;

    public CourseProperties(
            @Value("${assessment.course.id:CS101}") String courseId,
            @Value("${assessment.course.name:Artificial Intelligence}") String courseName,
            @Value("${assessment.course.capacity:3}") int capacity) {

        if (courseId == null || courseId.isBlank()) {
            throw new IllegalArgumentException("Course ID must not be blank.");
        }
        if (courseName == null || courseName.isBlank()) {
            throw new IllegalArgumentException("Course name must not be blank.");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Course capacity must be greater than zero.");
        }

        this.courseId = courseId.trim().toUpperCase();
        this.courseName = courseName.trim();
        this.capacity = capacity;
    }

    public String getCourseId() {
        return courseId;
    }

    public String getCourseName() {
        return courseName;
    }

    public int getCapacity() {
        return capacity;
    }
}
