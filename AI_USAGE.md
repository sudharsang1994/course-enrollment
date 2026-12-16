# AI-Assisted Engineering Record

## Assessment context

This record describes how AI assistance was used for the `course-enrollment` project and its bounded course-waitlist feature. It distinguishes AI contributions from the decisions and verification performed in this workspace. The running application does not call an AI model.

## AI tool

- **Tool:** GitHub Copilot in VS Code, accessed through the Copilot SDK.
- **Use:** Requirement interpretation, implementation and test assistance, documentation, and verification support.

## Prompt and decision log

**Prompt wording note:** The prompts below are faithfully paraphrased from the requests made during this work; they are not verbatim transcripts.

### 1. Initial implementation request

**Prompt (paraphrased)**

> Help me implement the course waitlist feature in this project. Provide the code needed for each relevant module, account for important edge cases, and explain how to use, run, and test the application in VS Code. Assume I am new to this technology stack and give me clear, step-by-step guidance.

**AI contribution:** Proposed and scaffolded a Java 21 Spring Boot REST service with an in-memory repository, enrollment/drop/waitlist behavior, request and response DTOs, exception handling, tests, and project documentation.

**Decision:** The implementation was reviewed and kept within the PDF's one-course scope. The in-memory approach was retained; no database, frontend, catalog, or multi-course support was added. The skip-but-retain policy for ineligible waitlisted learners was retained and documented.

**Files informed:** Java source and tests, `README.md`, `DESIGN.md`, and this record.

### 2. Assessment-gap review and test fixes

**Prompts (paraphrased)**

> Compare the project with the assessment PDF and identify any requirements or deliverables that are missing or incomplete.

> Implement the identified gaps, including the necessary test corrections, and verify the changes.

**AI review summary:** Identified that the skip-and-retain test tried to make an already-enrolled learner ineligible, which the service correctly rejects. Also identified a deadlock in the concurrency test: it waited for 20 workers to signal readiness although only 10 threads could run, and the first 10 waited on the start latch.

**Decision:** Accepted the findings and corrected the test setup and latch. The revised eligibility test puts the ineligible learner on the waitlist before changing their status, then checks that the next eligible learner is promoted and the ineligible learner remains queued. The concurrency test waits for the 10 available worker threads before releasing the start latch.

**Files changed:** `src/test/java/com/assessment/coursewaitlist/service/CourseRegistrationServiceTest.java`, `src/test/java/com/assessment/coursewaitlist/service/CourseRegistrationConcurrencyTest.java`.

### 3. Course name correction

**Prompt (paraphrased)**

> Set the course name in the project to "Artificial Intelligence" and keep the relevant configuration, documentation, and tests consistent.

**AI contribution and decision:** Updated the configured course name and its fallback default to `Artificial Intelligence`, and aligned the README and test fixtures with that name. The course ID remains `CS101`; its capacity remains 3.

**Files changed:** `src/main/resources/application.properties`, `src/main/java/com/assessment/coursewaitlist/config/CourseProperties.java`, `README.md`, and the two service test files listed above.

### 4. Capacity walkthrough documentation

**Prompt (paraphrased)**

> Add a Markdown walkthrough for testing the capacity-three scenario: enroll three learners, then submit a fourth and verify that they are waitlisted.

**AI contribution and decision:** Added a README walkthrough showing three eligible learners enrolling, a fourth joining the waitlist, and status/waitlist GET requests to verify the result. This documents the existing capacity behavior; it does not add a new product feature.

**File changed:** `README.md`.

### 5. Project name update

**Prompt (paraphrased)**

> Rename the project to "course-enrollment".

**Decision:** Updated the Maven artifact/name, Spring application name, VS Code launch configuration labels, and project-facing document titles. Kept the workspace folder and Java package/class names unchanged.

**Files changed:** `pom.xml`, `src/main/resources/application.properties`, `.vscode/launch.json`, `README.md`, and `DESIGN.md`.

## Design decisions recorded

| Topic | Decision | Rationale |
|---|---|---|
| Scope | One configured course offering | Follows the assessment boundary; no course catalog or multi-course feature. |
| Persistence | In-memory repository | The assessment permits this fallback and discourages adding a database unless the starter requires one. |
| Eligibility | Learners without the prerequisite are rejected at enrollment. | Prevents ineligible enrollment and waitlisting. |
| Waitlist policy | Skip, but retain, an ineligible queued learner during promotion. | Promotes the earliest currently eligible learner while preserving the skipped learner's FIFO position. |
| Concurrency | Synchronize compound state changes within the process. | Protects enrollment capacity and promotion in this single-JVM implementation; it is not a distributed lock. |

These decisions and the project's limitations are described in more detail in `DESIGN.md`.

## Verification evidence

**Verification date:** 2026-12-17  
**Environment:** macOS, Apache Maven 3.9.11, Eclipse Temurin OpenJDK 21.0.13.1 (ARM64).

**Full test and package command run**

```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/temurin-21.0.13+2.jdk/Contents/Home" \
PATH="$HOME/Library/Java/JavaVirtualMachines/temurin-21.0.13+2.jdk/Contents/Home/bin:$PATH" \
"$HOME/.local/bin/mvn" -B clean install
```

**Observed result:** `BUILD SUCCESS`. Maven compiled for Java 21, ran 16 tests with 0 failures, 0 errors, and 0 skipped tests, packaged the executable Spring Boot JAR, and installed it in the local Maven repository.

**Test breakdown:** 2 controller tests, 13 service tests, and 1 concurrency test. The tests cover enrollment with available capacity, full-capacity waitlisting, duplicate requests, FIFO promotion, prerequisite rejection, skip-and-retain behavior, invalid/repeated drops, and concurrent enrollment.

**Not claimed by this verification:** No manual Swagger/API scenario run is recorded here. Automated tests and packaging do not by themselves prove that every API scenario was manually exercised.

## Review and responsibility

AI assistance was used to generate and revise code and documentation. The test findings above were checked against the service behavior, corrected, and verified by running the suite on JDK 21 in this workspace. The candidate remains responsible for reviewing the full submission, confirming any assumptions against the supplied starter, and accepting the final design and code.
