package com.assessment.coursewaitlist.service;

import com.assessment.coursewaitlist.config.CourseProperties;
import com.assessment.coursewaitlist.dto.DropResponse;
import com.assessment.coursewaitlist.dto.PrerequisiteUpdateResponse;
import com.assessment.coursewaitlist.dto.RegistrationResponse;
import com.assessment.coursewaitlist.dto.WaitlistLearnerResponse;
import com.assessment.coursewaitlist.exception.CourseNotFoundException;
import com.assessment.coursewaitlist.exception.InvalidRequestException;
import com.assessment.coursewaitlist.exception.LearnerNotFoundException;
import com.assessment.coursewaitlist.model.CourseStatus;
import com.assessment.coursewaitlist.model.DropStatus;
import com.assessment.coursewaitlist.model.Learner;
import com.assessment.coursewaitlist.model.RegistrationStatus;
import com.assessment.coursewaitlist.model.WaitlistEntry;
import com.assessment.coursewaitlist.repository.InMemoryCourseRegistrationRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class CourseRegistrationService {

    private final InMemoryCourseRegistrationRepository repository;
    private final CourseProperties course;

    public CourseRegistrationService(
            InMemoryCourseRegistrationRepository repository,
            CourseProperties course) {
        this.repository = repository;
        this.course = course;
    }

    public RegistrationResponse enroll(
            String requestedCourseId, String requestedLearnerId, boolean prerequisiteCompleted) {

        String courseId = validateCourseId(requestedCourseId);
        String learnerId = normalizeLearnerId(requestedLearnerId);

        synchronized (repository) {
            if (repository.isEnrolled(learnerId)) {
                return registrationResponse(learnerId, RegistrationStatus.ALREADY_ENROLLED,
                        "Learner is already enrolled.", null);
            }

            if (repository.isWaitlisted(learnerId)) {
                return registrationResponse(learnerId, RegistrationStatus.ALREADY_WAITLISTED,
                        "Learner is already on the waitlist; no duplicate entry was created.",
                        waitlistPosition(learnerId));
            }

            Learner learner = new Learner(learnerId, prerequisiteCompleted);
            repository.saveLearner(learner);

            if (!learner.prerequisiteCompleted()) {
                return registrationResponse(learnerId, RegistrationStatus.PREREQUISITE_NOT_MET,
                        "Enrollment rejected because the required prerequisite is incomplete.", null);
            }

            if (repository.enrolledCount() < course.getCapacity()) {
                repository.addEnrollment(learnerId);
                return registrationResponse(learnerId, RegistrationStatus.ENROLLED,
                        "Enrollment successful.", null);
            }

            repository.addToWaitlist(learnerId);
            return registrationResponse(learnerId, RegistrationStatus.WAITLISTED,
                    "Course is full. Learner added to the waitlist.", waitlistPosition(learnerId));
        }
    }

    public DropResponse drop(String requestedCourseId, String requestedLearnerId) {
        validateCourseId(requestedCourseId);
        String learnerId = normalizeLearnerId(requestedLearnerId);

        synchronized (repository) {
            if (!repository.removeEnrollment(learnerId)) {
                return new DropResponse(course.getCourseId(), learnerId,
                        DropStatus.NOT_ENROLLED,
                        "Learner is not currently enrolled; no state was changed.",
                        null, repository.enrolledCount(), course.getCapacity(),
                        course.getCapacity() - repository.enrolledCount());
            }

            String promotedLearnerId = promoteEarliestEligibleLearner();

            if (promotedLearnerId != null) {
                return new DropResponse(course.getCourseId(), learnerId,
                        DropStatus.DROPPED_AND_PROMOTED,
                        "Learner dropped successfully and the earliest eligible waitlisted learner was promoted.",
                        promotedLearnerId, repository.enrolledCount(), course.getCapacity(),
                        course.getCapacity() - repository.enrolledCount());
            }

            return new DropResponse(course.getCourseId(), learnerId,
                    DropStatus.DROPPED_NO_ELIGIBLE_WAITLISTED_LEARNER,
                    "Learner dropped successfully. No eligible waitlisted learner was available; the seat remains open.",
                    null, repository.enrolledCount(), course.getCapacity(),
                    course.getCapacity() - repository.enrolledCount());
        }
    }

    /**
     * Small support operation to model a learner completing the prerequisite
     * after joining the waitlist. It is included to make the skip-but-retain
     * policy observable and testable; it is not a general learner-management API.
     */
    public PrerequisiteUpdateResponse updatePrerequisite(
            String requestedCourseId, String requestedLearnerId, boolean completed) {

        validateCourseId(requestedCourseId);
        String learnerId = normalizeLearnerId(requestedLearnerId);

        synchronized (repository) {
            Learner existing = repository.findLearner(learnerId)
                    .orElseThrow(() -> new LearnerNotFoundException(learnerId));

            if (repository.isEnrolled(learnerId) && !completed) {
                throw new InvalidRequestException(
                        "Cannot mark the prerequisite incomplete while the learner is enrolled.");
            }

            repository.saveLearner(new Learner(learnerId, completed));

            String promoted = null;
            if (completed && repository.enrolledCount() < course.getCapacity()) {
                promoted = promoteEarliestEligibleLearner();
            }

            String message = promoted == null
                    ? "Prerequisite status updated."
                    : "Prerequisite status updated and learner " + promoted + " was promoted.";

            return new PrerequisiteUpdateResponse(
                    course.getCourseId(), learnerId, completed, promoted, message);
        }
    }

    public CourseStatus getStatus(String requestedCourseId) {
        validateCourseId(requestedCourseId);
        synchronized (repository) {
            int enrolled = repository.enrolledCount();
            return new CourseStatus(course.getCourseId(), course.getCourseName(),
                    course.getCapacity(), enrolled, course.getCapacity() - enrolled,
                    repository.waitlistCount());
        }
    }

    public List<String> getEnrolledLearners(String requestedCourseId) {
        validateCourseId(requestedCourseId);
        synchronized (repository) {
            return repository.enrolledLearnerIds();
        }
    }

    public List<WaitlistLearnerResponse> getWaitlist(String requestedCourseId) {
        validateCourseId(requestedCourseId);
        synchronized (repository) {
            List<WaitlistEntry> entries = repository.waitlistEntriesInFifoOrder();
            return IntStream.range(0, entries.size())
                    .mapToObj(index -> {
                        WaitlistEntry entry = entries.get(index);
                        Learner learner = repository.findLearner(entry.learnerId()).orElseThrow();
                        return new WaitlistLearnerResponse(
                                entry.learnerId(), index + 1, learner.prerequisiteCompleted(),
                                entry.joinedAt());
                    })
                    .collect(Collectors.toCollection(ArrayList::new));
        }
    }

    private String promoteEarliestEligibleLearner() {
        if (repository.enrolledCount() >= course.getCapacity()) {
            return null;
        }

        // Select from a snapshot so removing the promoted entry cannot affect traversal.
        WaitlistEntry eligibleEntry = repository.waitlistEntriesInFifoOrder().stream()
                .filter(entry -> {
                    Learner learner = repository.findLearner(entry.learnerId()).orElse(null);
                    return learner != null && learner.prerequisiteCompleted()
                            && !repository.isEnrolled(entry.learnerId());
                })
                .findFirst()
                .orElse(null);

        if (eligibleEntry == null) {
            return null;
        }

        repository.removeFromWaitlist(eligibleEntry.learnerId());
        repository.addEnrollment(eligibleEntry.learnerId());
        return eligibleEntry.learnerId();
    }

    private int waitlistPosition(String learnerId) {
        List<WaitlistEntry> entries = repository.waitlistEntriesInFifoOrder();
        return IntStream.range(0, entries.size())
                .filter(index -> entries.get(index).learnerId().equals(learnerId))
                .map(index -> index + 1)
                .findFirst()
                .orElse(0);
    }

    private RegistrationResponse registrationResponse(
            String learnerId, RegistrationStatus status, String message, Integer position) {
        return new RegistrationResponse(course.getCourseId(), learnerId, status, message,
                repository.enrolledCount(), course.getCapacity(), position);
    }

    private String validateCourseId(String requestedCourseId) {
        if (requestedCourseId == null || requestedCourseId.isBlank()) {
            throw new InvalidRequestException("courseId is required.");
        }
        String normalized = requestedCourseId.trim().toUpperCase(Locale.ROOT);
        if (!course.getCourseId().equals(normalized)) {
            throw new CourseNotFoundException(normalized);
        }
        return normalized;
    }

    private String normalizeLearnerId(String requestedLearnerId) {
        if (requestedLearnerId == null || requestedLearnerId.isBlank()) {
            throw new InvalidRequestException("learnerId is required.");
        }
        String normalized = requestedLearnerId.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() > 50 || !normalized.matches("[A-Z0-9_-]+")) {
            throw new InvalidRequestException(
                    "learnerId must be 1-50 characters and contain only letters, numbers, underscores or hyphens.");
        }
        return normalized;
    }
}
