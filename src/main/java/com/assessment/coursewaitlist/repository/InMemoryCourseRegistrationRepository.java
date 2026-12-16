package com.assessment.coursewaitlist.repository;

import com.assessment.coursewaitlist.model.Learner;
import com.assessment.coursewaitlist.model.WaitlistEntry;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Process-local store for the no-starter fallback permitted by the assessment.
 * Service operations synchronize on this repository to make multi-step state
 * transitions atomic within this single application instance.
 */
@Repository
public class InMemoryCourseRegistrationRepository {

    private final Map<String, Learner> learners = new LinkedHashMap<>();
    private final Set<String> enrolledLearnerIds = new LinkedHashSet<>();
    private final Map<String, WaitlistEntry> waitlistByLearnerId = new LinkedHashMap<>();
    private long nextSequence = 1;

    public synchronized Optional<Learner> findLearner(String learnerId) {
        return Optional.ofNullable(learners.get(learnerId));
    }

    public synchronized void saveLearner(Learner learner) {
        learners.put(learner.learnerId(), learner);
    }

    public synchronized boolean isEnrolled(String learnerId) {
        return enrolledLearnerIds.contains(learnerId);
    }

    public synchronized boolean isWaitlisted(String learnerId) {
        return waitlistByLearnerId.containsKey(learnerId);
    }

    public synchronized boolean addEnrollment(String learnerId) {
        return enrolledLearnerIds.add(learnerId);
    }

    public synchronized boolean removeEnrollment(String learnerId) {
        return enrolledLearnerIds.remove(learnerId);
    }

    public synchronized int enrolledCount() {
        return enrolledLearnerIds.size();
    }

    public synchronized List<String> enrolledLearnerIds() {
        return new ArrayList<>(enrolledLearnerIds);
    }

    public synchronized boolean addToWaitlist(String learnerId) {
        if (waitlistByLearnerId.containsKey(learnerId)) {
            return false;
        }
        waitlistByLearnerId.put(
                learnerId,
                new WaitlistEntry(learnerId, nextSequence++, Instant.now())
        );
        return true;
    }

    public synchronized void removeFromWaitlist(String learnerId) {
        waitlistByLearnerId.remove(learnerId);
    }

    public synchronized List<WaitlistEntry> waitlistEntriesInFifoOrder() {
        return new ArrayList<>(waitlistByLearnerId.values());
    }

    public synchronized int waitlistCount() {
        return waitlistByLearnerId.size();
    }

    public synchronized Optional<WaitlistEntry> findWaitlistEntry(String learnerId) {
        return Optional.ofNullable(waitlistByLearnerId.get(learnerId));
    }
}
