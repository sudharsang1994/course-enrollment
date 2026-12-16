package com.assessment.coursewaitlist.service;

import com.assessment.coursewaitlist.config.CourseProperties;
import com.assessment.coursewaitlist.dto.DropResponse;
import com.assessment.coursewaitlist.dto.RegistrationResponse;
import com.assessment.coursewaitlist.model.DropStatus;
import com.assessment.coursewaitlist.model.RegistrationStatus;
import com.assessment.coursewaitlist.repository.InMemoryCourseRegistrationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CourseRegistrationServiceTest {

    private CourseRegistrationService service;

    @BeforeEach
    void setUp() {
        service = new CourseRegistrationService(
                new InMemoryCourseRegistrationRepository(),
                new CourseProperties("CS101", "Artificial Intelligence", 2)
        );
    }

    @Test
    void enrollsEligibleLearnerWhenSeatIsAvailable() {
        RegistrationResponse response = service.enroll("CS101", "S001", true);

        assertEquals(RegistrationStatus.ENROLLED, response.status());
        assertEquals(1, response.enrolledCount());
        assertEquals(2, response.capacity());
    }

    @Test
    void rejectsIneligibleLearnerWithoutChangingEnrollmentOrWaitlist() {
        RegistrationResponse response = service.enroll("CS101", "S001", false);

        assertEquals(RegistrationStatus.PREREQUISITE_NOT_MET, response.status());
        assertEquals(0, service.getStatus("CS101").enrolledCount());
        assertEquals(0, service.getStatus("CS101").waitlistCount());
    }

    @Test
    void addsEligibleLearnerToWaitlistWhenCourseIsFull() {
        service.enroll("CS101", "S001", true);
        service.enroll("CS101", "S002", true);

        RegistrationResponse response = service.enroll("CS101", "S003", true);

        assertEquals(RegistrationStatus.WAITLISTED, response.status());
        assertEquals(1, response.waitlistPosition());
        assertEquals(2, service.getStatus("CS101").enrolledCount());
        assertEquals(1, service.getStatus("CS101").waitlistCount());
    }

    @Test
    void duplicateEnrollmentDoesNotCreateDuplicateEnrollmentOrWaitlistEntry() {
        service.enroll("CS101", "S001", true);
        RegistrationResponse duplicateEnrolled = service.enroll("CS101", "S001", true);
        service.enroll("CS101", "S002", true);
        service.enroll("CS101", "S003", true);
        RegistrationResponse duplicateWaitlisted = service.enroll("CS101", "S003", true);

        assertEquals(RegistrationStatus.ALREADY_ENROLLED, duplicateEnrolled.status());
        assertEquals(RegistrationStatus.ALREADY_WAITLISTED, duplicateWaitlisted.status());
        assertEquals(2, service.getStatus("CS101").enrolledCount());
        assertEquals(1, service.getStatus("CS101").waitlistCount());
    }

    @Test
    void droppingEnrolledLearnerPromotesEarliestEligibleWaitlistedLearner() {
        service.enroll("CS101", "S001", true);
        service.enroll("CS101", "S002", true);
        service.enroll("CS101", "S003", true);
        service.enroll("CS101", "S004", true);

        DropResponse response = service.drop("CS101", "S001");

        assertEquals(DropStatus.DROPPED_AND_PROMOTED, response.status());
        assertEquals("S003", response.promotedLearnerId());
        assertEquals(2, service.getStatus("CS101").enrolledCount());
        assertEquals(1, service.getStatus("CS101").waitlistCount());
        assertEquals("S004", service.getWaitlist("CS101").getFirst().learnerId());
    }

    @Test
    void skipsButRetainsIneligibleFrontEntryAndPromotesNextEligibleLearner() {
        service.enroll("CS101", "S001", true);
        service.enroll("CS101", "S002", true);
        service.enroll("CS101", "S003", true); // first in waitlist
        service.enroll("CS101", "S004", true); // second in waitlist

        service.updatePrerequisite("CS101", "S003", false);
        DropResponse response = service.drop("CS101", "S001");

        assertEquals(DropStatus.DROPPED_AND_PROMOTED, response.status());
        assertEquals("S004", response.promotedLearnerId());
        assertEquals(2, service.getStatus("CS101").enrolledCount());

        var remaining = service.getWaitlist("CS101");
        assertEquals(1, remaining.size());
        assertEquals("S003", remaining.getFirst().learnerId());
        assertFalse(remaining.getFirst().prerequisiteCompleted());
    }

    @Test
    void leavesSeatOpenWhenNoWaitlistedLearnerIsEligible() {
        service.enroll("CS101", "S001", true);
        service.enroll("CS101", "S002", true);
        service.enroll("CS101", "S003", true);
        service.updatePrerequisite("CS101", "S003", false);

        DropResponse response = service.drop("CS101", "S001");

        assertEquals(DropStatus.DROPPED_NO_ELIGIBLE_WAITLISTED_LEARNER, response.status());
        assertNull(response.promotedLearnerId());
        assertEquals(1, service.getStatus("CS101").availableSeats());
        assertEquals(1, service.getStatus("CS101").waitlistCount());
    }

    @Test
    void completingPrerequisiteCanPromoteRetainedLearnerIntoAnOpenSeat() {
        service.enroll("CS101", "S001", true);
        service.enroll("CS101", "S002", true);
        service.enroll("CS101", "S003", true);
        service.updatePrerequisite("CS101", "S003", false);
        service.drop("CS101", "S001");

        var response = service.updatePrerequisite("CS101", "S003", true);

        assertEquals("S003", response.promotedLearnerId());
        assertEquals(2, service.getStatus("CS101").enrolledCount());
        assertEquals(0, service.getStatus("CS101").waitlistCount());
    }

    @Test
    void duplicateDropReturnsNotEnrolledAndDoesNotCorruptState() {
        service.enroll("CS101", "S001", true);
        service.drop("CS101", "S001");

        DropResponse secondDrop = service.drop("CS101", "S001");

        assertEquals(DropStatus.NOT_ENROLLED, secondDrop.status());
        assertEquals(0, service.getStatus("CS101").enrolledCount());
        assertEquals(0, service.getStatus("CS101").waitlistCount());
        assertEquals(2, service.getStatus("CS101").availableSeats());
    }

    @Test
    void rejectsUnknownCourse() {
        assertThrows(RuntimeException.class,
                () -> service.enroll("UNKNOWN", "S001", true));
    }

    @Test
    void rejectsInvalidLearnerId() {
        assertThrows(RuntimeException.class,
                () -> service.enroll("CS101", "bad learner id", true));
        assertThrows(RuntimeException.class,
                () -> service.enroll("CS101", "   ", true));
    }

    @Test
    void normalizesLearnerIdsToAvoidCaseAndWhitespaceDuplicates() {
        service.enroll("CS101", " s001 ", true);

        RegistrationResponse duplicate = service.enroll("cs101", "S001", true);

        assertEquals(RegistrationStatus.ALREADY_ENROLLED, duplicate.status());
        assertEquals(1, service.getStatus("CS101").enrolledCount());
    }

    @Test
    void cannotUpdatePrerequisiteForUnknownLearner() {
        assertThrows(RuntimeException.class,
                () -> service.updatePrerequisite("CS101", "S404", true));
    }
}
