package com.assessment.coursewaitlist.controller;

import com.assessment.coursewaitlist.dto.DropResponse;
import com.assessment.coursewaitlist.dto.EnrollmentRequest;
import com.assessment.coursewaitlist.dto.PrerequisiteUpdateRequest;
import com.assessment.coursewaitlist.dto.PrerequisiteUpdateResponse;
import com.assessment.coursewaitlist.dto.RegistrationResponse;
import com.assessment.coursewaitlist.dto.WaitlistLearnerResponse;
import com.assessment.coursewaitlist.model.CourseStatus;
import com.assessment.coursewaitlist.model.DropStatus;
import com.assessment.coursewaitlist.model.RegistrationStatus;
import com.assessment.coursewaitlist.service.CourseRegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/courses/{courseId}")
public class CourseRegistrationController {

    private final CourseRegistrationService service;

    public CourseRegistrationController(CourseRegistrationService service) {
        this.service = service;
    }

    @PostMapping("/enrollments")
    public ResponseEntity<RegistrationResponse> enroll(
            @PathVariable String courseId,
            @Valid @RequestBody EnrollmentRequest request) {

        RegistrationResponse response = service.enroll(
                courseId, request.learnerId(), request.prerequisiteCompleted());

        HttpStatus status = switch (response.status()) {
            case ENROLLED -> HttpStatus.CREATED;
            case WAITLISTED -> HttpStatus.ACCEPTED;
            case ALREADY_ENROLLED, ALREADY_WAITLISTED -> HttpStatus.OK;
            case PREREQUISITE_NOT_MET -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        return ResponseEntity.status(status).body(response);
    }

    @DeleteMapping("/enrollments/{learnerId}")
    public ResponseEntity<DropResponse> drop(
            @PathVariable String courseId,
            @PathVariable String learnerId) {

        DropResponse response = service.drop(courseId, learnerId);
        if (response.status() == DropStatus.NOT_ENROLLED) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/learners/{learnerId}/prerequisite")
    public ResponseEntity<PrerequisiteUpdateResponse> updatePrerequisite(
            @PathVariable String courseId,
            @PathVariable String learnerId,
            @Valid @RequestBody PrerequisiteUpdateRequest request) {

        return ResponseEntity.ok(service.updatePrerequisite(
                courseId, learnerId, request.prerequisiteCompleted()));
    }

    @GetMapping("/status")
    public CourseStatus status(@PathVariable String courseId) {
        return service.getStatus(courseId);
    }

    @GetMapping("/enrollments")
    public List<String> enrolled(@PathVariable String courseId) {
        return service.getEnrolledLearners(courseId);
    }

    @GetMapping("/waitlist")
    public List<WaitlistLearnerResponse> waitlist(@PathVariable String courseId) {
        return service.getWaitlist(courseId);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
