# SkillConnect – Learning Notes

## Phase 1: Architecture, Contracts, and Repository Foundations

### 1. Contract-First Design
- **Concept:** Define API endpoints, request/response schemas, status codes, and database structures before writing application code.
- **Why it matters in SkillConnect:** With 3 separate backend services and a React frontend, locking the JSON field names, ports (`8081`, `8082`, `8083`, `5173`), and error codes upfront prevents integration mismatches later.

### 2. REST Resource Naming Conventions
- Use **plural nouns** for resource collections (`/api/courses`, `/api/enrollments`) rather than verbs (`/getCourses`, `/createEnrollment`).
- Use HTTP methods to express actions: `GET` (read), `POST` (create), `PUT` (full update), `PATCH` (partial state update like enrollment status), `DELETE` (remove).
- Keep authentication actions under `/api/auth/register`, `/api/auth/login`, and `/api/auth/me`.

### 3. Semantic HTTP Status Codes
- `201 Created` for successful resource creation (`POST`), `204 No Content` for successful deletion (`DELETE`).
- Distinguish `401 Unauthorized` (not authenticated / bad JWT or credentials) from `403 Forbidden` (authenticated, but insufficient role or ownership).
- Use `409 Conflict` for business-rule uniqueness violations (duplicate email or duplicate `(student_id, course_id)` enrollment).
- Use `503 Service Unavailable` when `enrollment-service` cannot reach `course-service` via `RestClient`.

### 4. Monorepo Layout
- Grouping `backend/auth-service`, `backend/course-service`, `backend/enrollment-service`, `frontend`, `database`, and `docs` in one repository keeps documentation synchronized with code changes and simplifies local setup.
- A clean `.gitignore` from day one prevents build outputs (`target/`, `node_modules/`, `dist/`) and secrets (`.env`) from entering Git history.

### 5. Database-per-Service & Logical References
- Each microservice owns its own MySQL schema (`skillconnect_auth_db`, `skillconnect_course_db`, `skillconnect_enrollment_db`).
- Instead of cross-schema foreign keys (which tightly couple databases), `enrollments` stores `student_id` and `course_id` as logical references, enforced at the application/API layer (`RestClient` check against `course-service`) and via `UNIQUE(student_id, course_id)`.

---

## Phase 2: Scaffolding, Maven Wrapper & Vite Setup

### 1. Apache Maven Wrapper (`mvnw` / `mvnw.cmd`)
- **Concept:** The Maven Wrapper (`mvnw` for Unix/macOS, `mvnw.cmd` for Windows) pins a specific Maven version (`3.9.9` via `.mvn/wrapper/maven-wrapper.properties`) inside the repository.
- **Why it matters in SkillConnect:** Developers and CI environments can build all 3 services consistently using `.\mvnw.cmd` without requiring a global `mvn` installation in `PATH`.
- **Windows Path Gotcha:** In Maven Wrapper `3.3.2` `only-script` mode, `mvnw.cmd` must quote `"%__MVNW_CMD__%"` when `%USERPROFILE%` contains spaces (e.g., `C:\Users\Priyansh PC`).

### 2. `@SpringBootApplication` Breakdown
- `@SpringBootApplication` is a convenience meta-annotation combining:
  - `@SpringBootConfiguration` (marks the class as a Spring configuration source)
  - `@EnableAutoConfiguration` (auto-configures beans like embedded Tomcat, Jackson, and Spring Data JPA based on classpath dependencies)
  - `@ComponentScan` (scans the base package and subpackages, e.g., `com.skillconnect.auth.*`, for `@RestController`, `@Service`, `@Repository`)

### 3. Externalized Database Credentials
- Instead of hardcoding MySQL credentials in `application.properties`, we use Spring placeholder syntax:
  - `spring.datasource.username=${DB_USERNAME:root}`
  - `spring.datasource.password=${DB_PASSWORD:}`
- Environment variables (`DB_USERNAME`, `DB_PASSWORD`) override defaults at runtime without ever committing real secrets to Git.

### 4. Vite SPA Entry Flow (`frontend/`)
- `index.html` provides the `<div id="root"></div>` mount point and loads `/src/main.jsx` as an ES module.
- `src/main.jsx` mounts React 19 via `createRoot(...)`, wraps `<App />` in `<BrowserRouter>` from `react-router-dom`, and imports global styles from `src/index.css`.
- `vite.config.js` pins the dev server to port `5173` (`strictPort: true`), and `.env.example` documents `VITE_*` API base URLs exposed via `import.meta.env`.

---

## Phase 3: Database Schemas, ORM & JPA Entity Modeling

### 1. ORM, JPA vs. Hibernate
- **ORM (Object-Relational Mapping):** Maps Java objects and fields to relational database tables and columns.
- **JPA (Jakarta Persistence API):** The standard specification (`jakarta.persistence.*` annotations like `@Entity`, `@Table`, `@Id`, `@Column`) defining how ORM works in Java.
- **Hibernate:** The concrete ORM implementation bundled with `spring-boot-starter-data-jpa` that executes SQL generation, entity lifecycle callbacks, and schema validation.

### 2. Core JPA Annotations (`@Entity`, `@Table`, `@Id`)
- `@Entity` marks a Java class as a persistent JPA entity.
- `@Table(name = "...", uniqueConstraints = ...)` binds the entity to a specific table and named unique constraints (`uk_users_email`, `uk_student_course`).
- `@Id` with `@GeneratedValue(strategy = GenerationType.IDENTITY)` delegates primary key generation to MySQL's `AUTO_INCREMENT`.

### 3. `BigDecimal` for Monetary Values
- `Course.fee` uses `java.math.BigDecimal` with `@Column(precision = 10, scale = 2)` mapped to MySQL `DECIMAL(10,2)`.
- Unlike `double` or `float`, `BigDecimal` avoids binary floating-point rounding errors in financial amounts.

### 4. `EnumType.STRING` + `@JdbcTypeCode(SqlTypes.VARCHAR)`
- Using `@Enumerated(EnumType.STRING)` stores readable enum names (`STUDENT`, `ADMIN`, `ENROLLED`, `CANCELLED`) instead of fragile ordinal integers.
- Adding Hibernate 6's `@JdbcTypeCode(SqlTypes.VARCHAR)` ensures Hibernate validates against `VARCHAR` columns in MySQL rather than expecting a native MySQL `ENUM(...)` column type.

### 5. `spring.jpa.hibernate.ddl-auto=validate`
- With `ddl-auto=validate`, Hibernate refuses to start if any JPA entity column type, nullability, length, or constraint mismatches the actual MySQL schema.
- Pairing explicit SQL scripts (`database/init-databases.sql`) with `ddl-auto=validate` catches schema drift immediately at startup.

---

## Phase 4: Auth Service, BCrypt, JWT & Spring Security

### 1. DTOs vs. JPA Entities
- Never expose JPA entities directly in REST requests or responses: `UserResponse` omits `password`, and `RegisterRequest` omits `role` so callers cannot self-assign `ADMIN` during public registration.
- Java 21 `record` classes provide concise, immutable DTOs with Jakarta Bean Validation (`@NotBlank`, `@Email`, `@Size`).

### 2. Constructor Dependency Injection
- Injecting dependencies via constructors (no field `@Autowired`) guarantees immutability (`final` fields), makes dependencies explicit, and allows pure unit testing with Mockito (`@InjectMocks`) without starting a Spring context.

### 3. BCrypt Password Hashing
- `BCryptPasswordEncoder` automatically generates a per-password random salt and embeds the cost factor in the hash, protecting against rainbow table attacks.
- `passwordEncoder.matches(raw, hashed)` verifies login passwords without ever decrypting the stored hash.

### 4. JWT Structure & Claims
- A JWT has three Base64URL parts: `Header.Payload.Signature` signed with HMAC-SHA (`Keys.hmacShaKeyFor`).
- SkillConnect's `JwtService` stores `sub` (`email`), `userId`, `role`, `iat`, and `exp` so downstream microservices (`course-service`, `enrollment-service`) can authorize requests statelessly.

### 5. Stateless Spring Security Filter Chain & Admin Seeding
- `SessionCreationPolicy.STATELESS` disables HTTP sessions; `JwtAuthenticationFilter` (`OncePerRequestFilter`) populates `SecurityContextHolder` per request when a valid `Bearer` token is present, and custom `AuthenticationEntryPoint`/`AccessDeniedHandler` emit structured JSON `401`/`403` responses.
- `AdminSeeder` (`CommandLineRunner`) idempotently creates the default `ADMIN` account on startup without logging plaintext credentials.

---

## Phase 5: Course Service, JPQL Search, Stateless JWT Validation & RBAC

### 1. Null-Ignoring Case-Insensitive JPQL Search
- `CourseRepository.searchCourses` uses `(:param IS NULL OR LOWER(c.field) LIKE LOWER(CONCAT('%', :param, '%')))` so optional `title` and `category` filters combine cleanly in one query without dynamic Criteria boilerplate.
- `CourseService.normalizeFilter` trims inputs and converts blank strings (`""` or `"   "`) to `null` before calling the repository so empty query parameters behave identically to omitted ones.

### 2. Single-Pass JWT Parsing (`JwtTokenValidator`)
- Downstream services like `course-service` do not issue tokens or query the `users` table; they only verify tokens signed with the shared `app.jwt.secret`.
- `JwtTokenValidator.parseValidClaims(String token)` parses and verifies the HS256 signature and expiration once per request, returning `Optional<Claims>`. `JwtAuthenticationFilter` reads `sub` and `role` from that single `Claims` object and clears `SecurityContextHolder` on invalid/expired tokens without leaking `500` errors.

### 3. Defense-in-Depth RBAC & `AccessDeniedException` Handling
- `SecurityConfig` restricts `POST`/`PUT`/`DELETE /api/courses/**` to `ROLE_ADMIN` at the filter chain level while permitting public `GET` catalog/search/health endpoints.
- `@EnableMethodSecurity` with `@PreAuthorize("hasRole('ADMIN')")` reinforces authorization at the controller method boundary. Because method-security `AccessDeniedException` (including `AuthorizationDeniedException`) propagates through Spring MVC before reaching the filter-level `AccessDeniedHandler`, `CourseExceptionHandler` explicitly handles `AccessDeniedException` and returns `403 Forbidden` JSON instead of letting `@ExceptionHandler(Exception.class)` turn it into `500`.

### 4. `@WebMvcTest` Security Slice Testing
- `CourseControllerTest` uses `@WebMvcTest(CourseController.class)` with `@MockitoBean CourseService`, importing `SecurityConfig`, `JwtTokenValidator`, `JwtAuthenticationFilter`, and `CourseExceptionHandler` to test real signed HS256 JWTs (`STUDENT` vs. `ADMIN`), Bean Validation (`400`), not-found errors (`404`), and RBAC status codes (`401`/`403`) without requiring a live MySQL instance.

---

## Phase 6: Enrollment Service, RestClient Resilience & IDOR Ownership Protection

### 1. Synchronous Inter-Service Calls with `RestClient` & Timeouts
- `RestClientConfig` configures explicit `SimpleClientHttpRequestFactory` timeouts (`3s` connect, `5s` read) so slow or offline downstream dependencies fail fast instead of exhausting Tomcat worker threads.
- `CourseClient.getCourseById` translates `404` into `CourseNotFoundException` (`404`) and network/5xx errors into `CourseServiceUnavailableException` (`503`) during enrollment writes, while `getCourseByIdSafe` returns `Optional.empty()` on reads so "My Enrollments" remains available even if `course-service` is temporarily down.

### 2. Dual-Layer Duplicate Enrollment Prevention
- `EnrollmentService.enrollStudent` checks `existsByStudentIdAndCourseId` before calling `course-service` or inserting, throwing `DuplicateEnrollmentException` (`409 Conflict`).
- At the database level, `UNIQUE(student_id, course_id)` (`uk_student_course`) prevents concurrent race-condition duplicates, mapped cleanly to `409 Conflict` by `EnrollmentExceptionHandler`'s `DataIntegrityViolationException` handler.

### 3. IDOR Prevention with `@AuthenticationPrincipal AuthenticatedUser`
- Role checks alone (`hasRole("STUDENT")`) do not stop Student A from enrolling or querying Student B's ID (**Insecure Direct Object Reference / IDOR**).
- `JwtAuthenticationFilter` extracts `userId` (`claims.get("userId", Number.class).longValue()`), `sub`, and `role` into `AuthenticatedUser`. `EnrollmentController` derives the acting student from `currentUser.userId()` on `POST /api/enrollments`, rejects mismatched `studentId` spoofing with `AccessDeniedException` (`403`), and restricts `GET` endpoints to the owning student or `ADMIN`.

---

## Phase 7A: React Frontend Foundation, Axios Interceptors & Auth Context

### 1. Multi-Service Axios Factory & Request Interceptor
- Because SkillConnect splits Auth (`8081`), Course (`8082`), and Enrollment (`8083`) into separate Spring Boot microservices, `httpClients.js` uses a factory (`createApiClient(baseURL)`) to configure consistent `10s` timeouts, JSON headers, and a shared request interceptor that injects `Authorization: Bearer <token>` from `localStorage` (`skillconnect_token`).
- Centralizing `extractApiError(error)` normalizes Spring Boot's `ErrorResponse` / `ApiErrorResponse` (`message` + `validationErrors` field map) alongside network/timeout errors so every form handles `400`, `401`, `409`, `503`, and offline states uniformly.

### 2. AuthContext Session Hydration & Route Guards
- `AuthProvider` persists `skillconnect_token` and `skillconnect_user` in `localStorage` and validates any existing token on initial mount via `GET /api/auth/me`. While validation runs, `initializing` prevents premature redirects inside `ProtectedRoute`.
- `ProtectedRoute` preserves `location.state.from` when redirecting unauthenticated users to `/login`, and redirects wrong-role users to `/courses` with a friendly `authMessage` banner rather than silently failing.
- Remember that client-side route guards improve UX only; real security is still enforced server-side by Spring Security and JWT validation on ports `8081`–`8083`.

---

## Phase 7B: Feature Pages, Role-Aware Enrollment & Graceful Fallbacks

### 1. Avoiding Empty Query Parameters in Search Requests
- `courseApi.searchCourses({ title, category })` only appends `title` and `category` to Axios `params` when non-empty after `.trim()`. This aligns cleanly with `CourseController`'s optional query parameters so unfiltered categories or blank search inputs do not send unnecessary empty query strings.

### 2. Graceful Degradation for Cross-Service Reads (`MyEnrollmentsPage`)
- Because `enrollment-service` treats `course-service` metadata as best-effort enrichment on reads (`CourseSummaryDto` is nullable), `MyEnrollmentsPage` explicitly guards `enrollment.course` and falls back to `"Course #<id> (Details currently unavailable)"` if a course was deleted or `course-service` is temporarily offline.

### 3. Inline Per-Row Confirmation & Reusable Add/Edit Forms
- `AdminDashboardPage` replaces blocking browser dialogs (`window.confirm`) with stateful per-row inline confirmation (`confirmDeleteId`), while `CourseForm` shares one controlled validation and backend `validationErrors` mapping flow across both Create (`POST`) and Edit (`PUT`) modes.
