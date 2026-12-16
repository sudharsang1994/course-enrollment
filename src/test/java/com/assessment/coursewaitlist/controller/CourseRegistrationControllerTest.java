package com.assessment.coursewaitlist.controller;

import com.assessment.coursewaitlist.dto.EnrollmentRequest;
import com.assessment.coursewaitlist.model.RegistrationStatus;
import com.assessment.coursewaitlist.service.CourseRegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CourseRegistrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void enrollmentEndpointReturnsCreatedForSuccessfulEnrollment() throws Exception {
        mockMvc.perform(post("/api/courses/CS101/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "learnerId": "HTTP001",
                                  "prerequisiteCompleted": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ENROLLED"))
                .andExpect(jsonPath("$.learnerId").value("HTTP001"));
    }

    @Test
    void enrollmentEndpointRejectsMissingPrerequisiteFlag() throws Exception {
        mockMvc.perform(post("/api/courses/CS101/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "learnerId": "HTTP002"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed."));
    }
}
