package com.assessment.coursewaitlist.service;

import com.assessment.coursewaitlist.config.CourseProperties;
import com.assessment.coursewaitlist.repository.InMemoryCourseRegistrationRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CourseRegistrationConcurrencyTest {

    @Test
    void simultaneousEnrollmentsNeverExceedCapacityOrCreateDuplicateRecords() throws Exception {
        var repository = new InMemoryCourseRegistrationRepository();
        var service = new CourseRegistrationService(
                repository, new CourseProperties("CS101", "Artificial Intelligence", 3));

        int requests = 20;
        int workerCount = 10;
        CountDownLatch ready = new CountDownLatch(Math.min(requests, workerCount));
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(workerCount)) {
            List<Future<?>> futures = new ArrayList<>();

            for (int i = 0; i < requests; i++) {
                final int learnerNumber = i;
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    service.enroll("CS101", "S" + learnerNumber, true);
                    return null;
                }));
            }

            ready.await();
            start.countDown();

            for (Future<?> future : futures) {
                future.get();
            }
        }

        assertEquals(3, service.getStatus("CS101").enrolledCount());
        assertEquals(17, service.getStatus("CS101").waitlistCount());
        assertEquals(requests,
                service.getStatus("CS101").enrolledCount()
                        + service.getStatus("CS101").waitlistCount());
    }
}
