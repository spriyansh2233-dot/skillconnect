# SkillConnect – Implementation Progress Tracker

**Current Phase:** Phase 10 — Final Review & Documentation Wrap-Up Completed  
**Last Updated:** 2026-12-02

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
- **Phase 7A — React Frontend Foundation & Authentication UI (`frontend/`):**
  - Created `frontend/.env` from `.env.example` defaults (`VITE_AUTH_API_URL`, `VITE_COURSE_API_URL`, `VITE_ENROLLMENT_API_URL`).
  - Implemented `src/api/httpClients.js` (`createApiClient`, JWT `Authorization: Bearer` request interceptor reading `skillconnect_token`, `authClient`, `courseClient`, `enrollmentClient`, and `extractApiError`) and `src/api/authApi.js` (`/api/auth/register`, `/api/auth/login`, `/api/auth/me`).
  - Implemented `src/context/AuthContext.jsx` (`AuthProvider` + `useAuth` hook) managing `user`, `token`, `initializing`, `isAuthenticated`, `isAdmin`, `isStudent`, `localStorage` persistence, and initial mount token validation via `getCurrentUser()`.
  - Implemented reusable components (`Navbar.jsx`, `ProtectedRoute.jsx`, `AlertBanner.jsx`), shared email validation (`src/utils/validation.js`), complete `LoginPage.jsx` and `RegisterPage.jsx` with client & backend error handling, plus Phase 7B stub pages (`CoursesPage.jsx`, `CourseDetailsPage.jsx`, `MyEnrollmentsPage.jsx`, `AdminDashboardPage.jsx`).
  - Wired `src/main.jsx`, `src/App.jsx` routes, and responsive CSS in `src/index.css`.
- **Phase 7B — Full Course Catalog, Enrollment Flow & Admin CRUD UI (`frontend/`):**
  - Implemented `src/api/courseApi.js` (`getAllCourses`, `searchCourses`, `getCourseById`, `createCourse`, `updateCourse`, `deleteCourse`) and `src/api/enrollmentApi.js` (`enrollInCourse`, `getEnrollmentsByStudent`, `checkEnrollment`), plus shared formatters in `src/utils/formatters.js`.
  - Built `CoursesPage.jsx` with dynamic category dropdown, title search/reset, `location.state.authMessage` banner, responsive course cards, and loading/error/empty states.
  - Built `CourseDetailsPage.jsx` with `404`/retry handling and role-aware enrollment actions (`Login to Enroll` for guests, `checkEnrollment` + `Enroll Now` / `Already Enrolled` for `STUDENT`, info redirect for `ADMIN`).
  - Built `MyEnrollmentsPage.jsx` displaying student enrollments, formatted dates/fees, `ENROLLED` badges, and graceful `"Course #<id> (Details currently unavailable)"` fallback when `enrollment.course` is `null`.
  - Built reusable `CourseForm.jsx` (Add/Edit validation matching backend constraints + `validationErrors` mapping) and `AdminDashboardPage.jsx` (course inventory table, inline delete confirmation, create/edit/delete feedback banners).
  - Extended `src/index.css` with responsive catalog grid, details layout, enrollment cards, and admin table/form styles.
- **Phase 8 — Frontend Feature Polish & UX Verification (`frontend/`):**
  - Verified production Vite bundle (`npm run build` — 116 modules transformed, 0 errors), client/server validation alignment, and multi-role UI flows.
- **Phase 9 — End-to-End Integration & Testing (`docs/postman/`, `scripts/`, `docs/test-results/`):**
  - Created Postman v2.1 collection (`docs/postman/SkillConnect.postman_collection.json`) covering 4 folders (Auth `8081`, Course `8082`, Enrollment `8083`, Cleanup) with collection variables and `pm.test(...)` assertions.
  - Created reusable PowerShell live API verification script (`scripts/verify-apis.ps1`) testing 23 positive, negative, RBAC, and IDOR scenarios with unique timestamped student emails and automatic cleanup.
  - Verified all 48 backend unit/MockMvc tests (`auth-service` 8/8, `course-service` 21/21, `enrollment-service` 19/19) and documented results in `docs/test-results/TEST_REPORT.md`.
- **Phase 10 — Final Review & Documentation Wrap-Up:**
  - Updated root `README.md` with full project overview, ASCII architecture diagram, service/port table, MySQL initialization, environment variables, startup guide, seeded credentials, testing summary (`48/48` Maven tests, `npm run build`, Postman collection, `scripts/verify-apis.ps1`), and `docs/screenshots/` reference list.
  - Synchronized final completion status across `docs/PROJECT_ROADMAP.md`, `docs/IMPLEMENTATION_PROGRESS.md`, `docs/ARCHITECTURE.md`, `docs/DATABASE_DESIGN.md`, `docs/API_DOCUMENTATION.md`, and expanded `docs/INTERVIEW_PREPARATION.md`.

## In Progress
- None.

## Pending
- None — all 10 project phases are completed (optional UI screenshots may be added to `docs/screenshots/` as needed).

## Known Bugs
- None.

## Next Task
- Project delivery complete; ready for demonstration, grading, or deployment packaging.
