# Design Specification — Course Enrollment Service

## Purpose and scope
A single-course service implementing learner enrollment, dropping and FIFO waitlist promotion. It is not a complete registration platform.

## Technology
Java 21, Spring Boot 3.5.x, Maven, REST, Swagger/OpenAPI, JUnit 5 and Mockito/test support.

## Enrollment and drop flow

```mermaid
flowchart TD
    A["Enrollment or drop request"] --> B["Controller validates HTTP input"]
    B --> C{"Input valid?"}
    C -- No --> E400["400 Bad Request"]
    C -- Yes --> D["Service validates course and learner"]
    D --> E{"Enrollment request?"}

    E -- Yes --> F{"Already enrolled or waitlisted?"}
    F -- Yes --> F1["Return duplicate status; do not change state"]
    F -- No --> G{"Prerequisite completed?"}
    G -- No --> E422["422 PREREQUISITE_NOT_MET"]
    G -- Yes --> H{"Seat available?"}
    H -- Yes --> I["Add learner to enrollments"]
    I --> I1["201 ENROLLED"]
    H -- No --> J["Append learner to FIFO waitlist"]
    J --> J1["202 WAITLISTED"]

    E -- No, drop request --> K{"Learner enrolled?"}
    K -- No --> E409["409 Conflict; no state change"]
    K -- Yes --> L["Remove learner from enrollments"]
    L --> M{"Eligible waitlisted learner exists?"}
    M -- Yes --> N["Promote earliest eligible learner"]
    N --> O["Keep skipped ineligible entries in place"]
    M -- No --> P["Leave the seat open"]
    O --> E200["200 OK"]
    P --> E200
```

In the promotion step, the service scans the waitlist in FIFO order. An ineligible entry is skipped but retained; the first eligible learner is promoted.

## Persistence decision
This standalone fallback uses an in-memory repository because the assessment explicitly permits it when no starter is supplied and says not to add a new database unless the starter requires one. H2 is intentionally not included. If the supplied starter requires persistence, preserve its persistence and transaction conventions instead.

## Service boundary
- `CourseRegistrationController`: HTTP request/response handling and DTO validation.
- `CourseRegistrationService`: enrollment, drop, prerequisite update for demonstration, status and read operations.
- `InMemoryCourseRegistrationRepository`: process-local state.
- `CourseProperties`: one course ID, name and capacity from application properties.
- `GlobalExceptionHandler`: consistent API error responses.

## Domain state
- Learners: learner ID and whether the prerequisite is completed.
- Enrollments: unique learner IDs.
- Waitlist: insertion-ordered entries with a sequence and timestamp.
- One configured offering.

## Assumptions
- Prerequisite: completion of Python Programming, represented by `prerequisiteCompleted`.
- Ineligible learners are rejected and do not join the waitlist.
- Eligible learners enroll if a seat exists; otherwise they join the waitlist once.
- Duplicate enrollment requests do not create duplicate records.
- Waitlist policy: skip-but-retain. When a seat opens, inspect in FIFO order, skip currently ineligible learners without removing/reordering them, and promote the earliest eligible learner.
- If no waitlisted learner is eligible, the seat remains open.
- A learner who later completes the prerequisite can be promoted when a seat is open. A small PATCH endpoint exists only to demonstrate this state change.
- A drop request for a learner who is not enrolled returns a conflict result and changes no state.

## Invariants
1. `0 <= enrolledCount <= capacity`.
2. No duplicate enrolled learner IDs.
3. No duplicate waitlist learner IDs.
4. A learner cannot be both enrolled and waitlisted.
5. Only eligible learners are enrolled or promoted.
6. Waitlist order remains FIFO.
7. Invalid or repeated drops do not mutate state.
8. Drop and promotion are one synchronized state transition.

## Concurrency
The in-memory repository is synchronized, and the service synchronizes compound operations on the repository monitor. This protects a single JVM process. It is not a distributed lock and does not coordinate multiple application instances.

## Limitations
State disappears on restart. The prerequisite flag is a simplified assessment input, not a verified academic record. The support PATCH endpoint is for demonstrating eligibility changes and is not an identity-secured administrative feature.
