# SkillConnect – Implementation Progress Tracker

**Current Phase:** Phase 6 — Student Enrollment Microservice (`enrollment-service`) Completed  
**Last Updated:** 2026-12-01

---

## Completed
- **Phase 1 — Monorepo Structure, Git Setup, and Core Documentation:**
  - Initialized local Git repository (`git init`), `.gitignore`, `README.md`, and 7 docs under `docs/`.
- **Phase 2A & 2B — Environment Verification & Project Scaffolding:**
  - Verified Java `21.0.11` LTS, Node.js `v24.14.1`, npm `11.11.0`, Git `2.53.0.windows.3`.
  - Scaffolded 3 Spring Boot `3.5.16` microservices (`8081`, `8082`, `8083`) with Apache Maven Wrapper (`3.9.9`) and React + Vite (`6.4.6`) frontend (`5173`).
- **Phase 3 — Master MySQL Script & JPA Entities:**
  - Created `database/init-databases.sql` and JPA entities (`Role`, `User`, `Course`, `EnrollmentStatus`, `Enrollment`).
- **Phase 4 — Auth Service (`8081`):**
  - Added `spring-boot-starter-security` and `jjwt` `0.12.6` (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) to `backend/auth-service/pom.xml`.
  - Configured JWT, CORS, and `AdminSeeder` properties in `backend/auth-service/src/main/resources/application.properties`.
  - Implemented `UserRepository`, Java 21 `record` DTOs (`RegisterRequest`, `LoginRequest`, `UserResponse`, `AuthResponse`, `ErrorResponse`), custom exceptions (`DuplicateEmailException`, `InvalidCredentialsException`, `ResourceNotFoundException`), and `GlobalExceptionHandler`.
  - Implemented `JwtService`, `CustomUserDetails`, `CustomUserDetailsService`, `JwtAuthenticationFilter`, and `SecurityConfig` (stateless JWT, BCrypt, CORS, JSON `401`/`403` handlers).
  - Implemented `AuthService`, `AuthController` (`/api/auth/register`, `/api/auth/login`, `/api/auth/me`), and `AdminSeeder`.
  - Added JUnit 5 + Mockito unit tests (`AuthServiceTest`, `JwtServiceTest`).
- **Phase 5A & 5B — Course Service (`8082`):**
  - Implemented `CourseRepository` (`findAllByOrderByCreatedAtDesc` and null-ignoring case-insensitive JPQL `searchCourses`), Java 21 `record` DTOs (`CourseRequest`, `CourseResponse`, `ApiErrorResponse`), `CourseNotFoundException`, `CourseExceptionHandler`, `CourseService`, `CourseController` (`/api/courses`), and `CourseSeeder` (5 sample SkillConnect courses).
  - Added `spring-boot-starter-security`, `jjwt` `0.12.6`, and `spring-security-test` to `backend/course-service/pom.xml`, plus `app.jwt.secret` and `app.cors.allowed-origins` in `application.properties`.
  - Implemented single-pass `JwtTokenValidator`, `JwtAuthenticationFilter`, and stateless `SecurityConfig` (`GET` public, `POST`/`PUT`/`DELETE` `ADMIN`-only, `@EnableMethodSecurity`, CORS, JSON `401`/`403` handlers).
  - Added `@PreAuthorize("hasRole('ADMIN')")` on write endpoints in `CourseController` and explicit `AccessDeniedException` -> `403` handling in `CourseExceptionHandler`.
  - Added `CourseServiceTest` (JUnit 5 + Mockito) and `CourseControllerTest` (`@WebMvcTest` + signed HS256 JWT MockMvc security/API tests).
- **Phase 6A & 6B — Enrollment Service (`8083`):**
  - Implemented `EnrollmentRepository` (`existsByStudentIdAndCourseId`, `findByStudentIdOrderByEnrollmentDateDesc`), Java 21 `record` DTOs (`EnrollmentRequest`, `CourseSummaryDto`, `EnrollmentResponse`, `EnrollmentCheckResponse`, `ApiErrorResponse`), custom exceptions (`DuplicateEnrollmentException`, `CourseNotFoundException`, `CourseServiceUnavailableException`), and `EnrollmentExceptionHandler` (`400`/`403`/`404`/`409`/`503`/`500`).
  - Configured `RestClientConfig` (`3s` connect / `5s` read timeouts) and `CourseClient` (`getCourseById` + graceful `getCourseByIdSafe`), `EnrollmentService`, and `EnrollmentController`.
  - Added `spring-boot-starter-security`, `jjwt` `0.12.6`, and `spring-security-test` to `backend/enrollment-service/pom.xml`, plus `app.jwt.secret` and `app.cors.allowed-origins` in `application.properties`.
  - Implemented `AuthenticatedUser`, single-pass `JwtTokenValidator`, `JwtAuthenticationFilter`, and `SecurityConfig` (stateless JWT, CORS, JSON `401`/`403` handlers, `POST /api/enrollments` `STUDENT`-only, `GET /api/enrollments/**` `STUDENT`/`ADMIN`), plus student-ownership IDOR checks in `EnrollmentController`.
  - Added `EnrollmentServiceTest` (JUnit 5 + Mockito) and `EnrollmentControllerTest` (`@WebMvcTest` + signed HS256 JWT MockMvc security & error-contract tests).

## In Progress
- **Phase 6 Verification:** Running `.\mvnw.cmd test` in `backend/enrollment-service`.

## Pending
- Start local MySQL 9.6 and execute `database/init-databases.sql`.
- **Phase 7–8:** React frontend (`5173`) foundation, routing, auth state, and feature pages.
- **Phase 9–10:** Integration testing, test result artifacts, and final wrap-up.

## Known Bugs
- None.

## Next Task
- Proceed to **Phase 7** (Frontend Foundation on `5173`) once MySQL initialization and `enrollment-service` tests are verified locally.
