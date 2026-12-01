# SkillConnect – Interview Preparation Q&A

Structured by project phase to connect SkillConnect's design decisions directly to common backend and full-stack interview questions.

---

## Phase 1: Architecture, Microservices & REST Design

### Q1. Why did you choose a Database-per-Service pattern instead of a single shared MySQL schema?
**Answer:** Database-per-Service ensures loose coupling between `auth-service`, `course-service`, and `enrollment-service`. Each service owns its schema (`skillconnect_auth_db`, `skillconnect_course_db`, `skillconnect_enrollment_db`) and can evolve its tables independently without breaking other services. Cross-service links use logical IDs (`student_id`, `course_id`) rather than database-level foreign keys.

### Q2. How do you prevent a student from enrolling in the same course twice without a cross-database foreign key?
**Answer:** In `skillconnect_enrollment_db.enrollments`, we enforce a composite unique constraint `UNIQUE(student_id, course_id)`. Before inserting, `enrollment-service` also verifies the course exists via `RestClient` to `course-service`. If a duplicate enrollment is attempted, the API returns `409 Conflict`.

### Q3. Why did you omit an API Gateway, Eureka, and Kafka in SkillConnect?
**Answer:** Per the project scope, SkillConnect has a fixed 3-service local topology (`8081`, `8082`, `8083`). Adding an API Gateway, Eureka discovery server, or Kafka broker would introduce operational complexity without solving an actual bottleneck here. Synchronous `RestClient` calls are sufficient because enrollment creation requires immediate course validation (`404` if missing, `503` if `course-service` is down).

### Q4. What is the difference between `401 Unauthorized` and `403 Forbidden` in your API contract?
**Answer:** `401 Unauthorized` means the client is not authenticated (missing/invalid/expired JWT or wrong login password). `403 Forbidden` means the client's JWT is valid, but their role or resource ownership does not permit the action (for example, a `STUDENT` attempting `POST /api/courses`).

### Q5. Why use stateless JWTs instead of server-side sessions?
**Answer:** Stateless JWTs allow `course-service` and `enrollment-service` to verify user identity and roles locally using the signing key, without querying `auth-service` or sharing session state in a database/Redis on every request.
