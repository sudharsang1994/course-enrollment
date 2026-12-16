# Course Enrollment — Java 21

## What this project does
A bounded Spring Boot REST service for enrollment and waitlist management in one course offering. It supports:
- Enroll an eligible learner if capacity is available.
- Add an eligible learner to the FIFO waitlist when full.
- Prevent duplicate enrollment and waitlist entries.
- Drop an enrolled learner.
- Promote the earliest currently eligible waitlisted learner.
- Skip but retain ineligible waitlisted learners.
- Return clear errors for invalid requests and repeated drops.

## Scope and persistence
This fallback uses an in-memory store. The assessment permits this when no starter is supplied and says not to add a new database unless the starter requires it. H2 is therefore not included.

## Requirements
- JDK 21
- Maven 3.9+ (or a Maven Wrapper added by your team)
- VS Code
- VS Code Extension Pack for Java
- Spring Boot Extension Pack (recommended)

Check versions:
```bash
java -version
mvn -version
```
The Java output should show version 21.

## Open in VS Code
1. Extract the ZIP file.
2. In VS Code choose **File → Open Folder**.
3. Select the extracted `course-waitlist-java21` folder (the folder containing `pom.xml`).
4. Install the Java Extension Pack and Spring Boot Extension Pack if prompted.
5. Wait for Maven project import and dependency downloads to finish.

## Run tests
Open VS Code Terminal → New Terminal. Make sure the terminal is in the folder containing `pom.xml`.

Windows PowerShell:
```powershell
mvn clean test
```
macOS/Linux:
```bash
mvn clean test
```

Run a single test class:
```bash
mvn -Dtest=CourseRegistrationServiceTest test
```

Run concurrency test:
```bash
mvn -Dtest=CourseRegistrationConcurrencyTest test
```

## Start the application
```bash
mvn spring-boot:run
```
Keep this terminal open while using the API.

Base URL: `http://localhost:8080`

Swagger UI:
`http://localhost:8080/swagger-ui/index.html`

OpenAPI JSON:
`http://localhost:8080/api-docs`

## Course configuration
Edit `src/main/resources/application.properties`:
```properties
assessment.course.id=CS101
assessment.course.name=Artificial Intelligence
assessment.course.capacity=3
```
Restart the application after changing these values.

## API examples

### 1. Enroll an eligible learner
`POST http://localhost:8080/api/courses/CS101/enrollments`

Body:
```json
{
  "learnerId": "S001",
  "prerequisiteCompleted": true
}
```
Expected: HTTP 201, status `ENROLLED`.

### 2. Capacity-3 scenario: enroll three learners, then waitlist the fourth

Start with an empty in-memory state (restart the application if needed). Send this request three times, changing `learnerId` to `S001`, `S002`, and `S003`:

`POST http://localhost:8080/api/courses/CS101/enrollments`

```json
{
  "learnerId": "S001",
  "prerequisiteCompleted": true
}
```

Each request should return HTTP 201 with status `ENROLLED`. After the third request, the course has 3 enrolled learners and 0 available seats.

Now send the same request with `"learnerId": "S004"`. It should return HTTP 202 with status `WAITLISTED` and `waitlistPosition: 1`. Capacity limits the number of enrolled learners; it does not reject additional eligible learners.

Verify the result:
- `GET http://localhost:8080/api/courses/CS101/status` should show `capacity: 3`, `enrolledCount: 3`, `availableSeats: 0`, and `waitlistCount: 1`.
- `GET http://localhost:8080/api/courses/CS101/waitlist` should show `S004` at position 1.

Use a unique learner ID for each enrollment request. If you need another enrollment seat instead of a waitlist entry, drop an enrolled learner or increase `assessment.course.capacity` in `application.properties` and restart the app.

### 3. Duplicate enrollment
Send the same learner ID again. Expected: `ALREADY_ENROLLED` or `ALREADY_WAITLISTED`; no duplicate is created.

### 4. Drop an enrolled learner
`DELETE http://localhost:8080/api/courses/CS101/enrollments/S001`

If an eligible waitlisted learner exists, the response identifies the promoted learner.

### 5. Ineligible enrollment
POST with `"prerequisiteCompleted": false`. Expected: HTTP 422 and `PREREQUISITE_NOT_MET`.

### 6. View course status
`GET http://localhost:8080/api/courses/CS101/status`

### 7. View enrolled learners
`GET http://localhost:8080/api/courses/CS101/enrollments`

### 8. View waitlist
`GET http://localhost:8080/api/courses/CS101/waitlist`

### 9. Change a waitlisted learner's prerequisite status (demonstration endpoint)
`PATCH http://localhost:8080/api/courses/CS101/learners/S004/prerequisite`

Body:
```json
{
  "prerequisiteCompleted": false
}
```
This support endpoint makes the skip-but-retain policy testable. If the learner becomes eligible while a seat is open, the service attempts promotion.

### 10. Invalid course
Use a course ID other than CS101. Expected: HTTP 404.

### 11. Repeated drop
Drop the same learner twice. The second request returns HTTP 409 and does not alter state.

## Important behavior notes
- Learner IDs are trimmed and normalized to uppercase.
- Learner IDs may contain letters, digits, `_` and `-`, up to 50 characters.
- An ineligible learner is rejected and is not put on the waitlist.
- A waitlisted learner who later becomes ineligible is skipped but retained during promotion.
- If no eligible waitlisted learner exists, a dropped seat remains open.
- All state is in memory and resets when the app restarts.

## Stop the application
In the terminal running Spring Boot, press `Ctrl+C`.

## Troubleshooting

### `mvn` is not recognized
Install Maven or use a Maven Wrapper. Close and reopen VS Code after updating PATH.

### `java` is not recognized
Install JDK 21 and add its `bin` directory to PATH. Restart VS Code.

### Java version is not 21
Set `JAVA_HOME` to the JDK 21 installation and ensure `%JAVA_HOME%\\bin` is on PATH (Windows).

### Port 8080 is already in use
Stop the other process or change `server.port=8081` in application.properties.

### Dependencies are still downloading
Wait for Maven import to finish, then rerun `mvn clean test`.

## Submission reminder
Before submitting, inspect and adapt this fallback to the supplied starter if one exists. Run the tests yourself and replace all PENDING verification entries in `AI_USAGE.md` with actual evidence. Complete the assessor's separate `Course-Registration-Rubric-Score.md` using the actual rubric.
