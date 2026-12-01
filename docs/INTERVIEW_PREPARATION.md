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

---

## Phases 3–6: Persistence, Security, RBAC & Inter-Service Resilience

### Q6. Why do all three services configure `spring.jpa.hibernate.ddl-auto=validate` instead of `update`?
**Answer:** Schema ownership is explicitly managed through `database/init-databases.sql`. Setting `ddl-auto=validate` ensures Hibernate verifies every JPA entity column, constraint, and data type (such as `DECIMAL(10,2)` for `Course.fee` and `@JdbcTypeCode(SqlTypes.VARCHAR)` for enums) at startup and fails fast on any schema drift instead of mutating production tables automatically.

### Q7. How does `auth-service` prevent privilege escalation during public signup?
**Answer:** `RegisterRequest` only accepts `fullName`, `email`, and `password`—it omits any `role` field. `AuthService` always assigns `Role.STUDENT` on `POST /api/auth/register`, hashes the password with `BCryptPasswordEncoder`, and leaves `ADMIN` provisioning to the idempotent `AdminSeeder` (`CommandLineRunner`).

### Q8. How are `ADMIN` write endpoints protected in `course-service`, and why is `AccessDeniedException` handled in `CourseExceptionHandler`?
**Answer:** `SecurityConfig` locks `POST`/`PUT`/`DELETE /api/courses/**` to `ROLE_ADMIN` in the filter chain while leaving `GET` catalog/search/health endpoints public, and `CourseController` reinforces this with `@EnableMethodSecurity` and `@PreAuthorize("hasRole('ADMIN')")`. Because method-security `AccessDeniedException` is thrown inside Spring MVC before reaching the filter-level `AccessDeniedHandler`, `CourseExceptionHandler` explicitly maps `AccessDeniedException` to `403 Forbidden` JSON so the catch-all `Exception` handler does not turn it into a `500`.

### Q9. How does `enrollment-service` prevent Insecure Direct Object Reference (IDOR) attacks?
**Answer:** `JwtAuthenticationFilter` extracts `userId`, `sub`, and `role` from the verified HS256 JWT into an `AuthenticatedUser` principal. In `EnrollmentController`, `POST /api/enrollments` enrolls `currentUser.userId()` and throws `AccessDeniedException` (`403`) if a request includes a mismatched `studentId`, while `GET /api/enrollments/student/{studentId}` and `GET /api/enrollments/check` reject any non-`ADMIN` user querying another student's ID.

### Q10. How does `enrollment-service` balance strict validation on writes with availability on reads when calling `course-service`?
**Answer:** `RestClientConfig` configures explicit `3s` connect and `5s` read timeouts on `courseRestClient`. On `POST /api/enrollments`, `CourseClient.getCourseById` translates missing courses to `404 Not Found` and downstream outages/timeouts to `503 Service Unavailable`. On `GET /api/enrollments/student/{studentId}`, `CourseClient.getCourseByIdSafe` returns `Optional.empty()` on failure so students can still view their enrollment records even if `course-service` is temporarily unreachable.

---

## Phases 7–9: Frontend Integration & End-to-End Testing

### Q11. How does the React frontend handle three separate backend origins and graceful degradation?
**Answer:** `src/api/httpClients.js` creates dedicated Axios instances (`authClient`, `courseClient`, `enrollmentClient`) pointing to ports `8081`, `8082`, and `8083`, with a shared request interceptor attaching `Authorization: Bearer <token>` from `localStorage` (`skillconnect_token`). `AuthContext` validates stored tokens on initial mount via `GET /api/auth/me`, and `MyEnrollmentsPage` falls back to `"Course #<id> (Details currently unavailable)"` whenever `enrollment.course` is `null`.

### Q12. How did you verify security, error contracts, and end-to-end behavior across the stack?
**Answer:** Each microservice has unit and `@WebMvcTest` MockMvc tests (48/48 passing across `auth-service` 8/8, `course-service` 21/21, and `enrollment-service` 19/19), the React app passes `npm run build` (`116` modules, `0` errors), and 23 live E2E scenarios—covering health checks, duplicate `409` conflicts, `ADMIN`/`STUDENT` RBAC `403`s, Bean Validation `400`s, `404`s, IDOR spoofing `403`s, and cleanup—are automated in `docs/postman/SkillConnect.postman_collection.json` and `scripts/verify-apis.ps1`.
