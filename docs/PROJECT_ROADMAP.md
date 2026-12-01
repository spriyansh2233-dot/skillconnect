# SkillConnect – Project Roadmap

This 10-phase roadmap tracks the end-to-end delivery of **SkillConnect**, from initial repository setup and contract-first documentation through microservice implementation, frontend integration, testing, and final readiness.

## Phase Overview

| Phase | Title | Scope Summary | Status |
| :---: | :--- | :--- | :---: |
| **1** | **Monorepo Structure, Git & Core Documentation** | Initialize Git, monorepo folders, `.gitignore`, `README.md`, and 7 living docs under `docs/`. | **Completed** |
| **2** | **Environment & Database Setup** | Verify Java, Maven, Node.js, and local MySQL; scaffold 3 Spring Boot services + React Vite frontend. | **Completed** *(live DB smoke-boot pending MySQL start)* |
| **3** | **Database Initialization & JPA Entities** | Create `database/init-databases.sql` and JPA entities (`User`, `Course`, `Enrollment`) aligned for `ddl-auto=validate`. | **Completed** *(SQL script ready for MySQL execution)* |
| **4** | **Auth Service (`8081`)** | Implement user registration, login, BCrypt password hashing, stateless JWT, Spring Security, AdminSeeder, and unit tests. | **Completed** |
| **5** | **Course Service (`8082`)** | Implement Course CRUD, case-insensitive JPQL search, Bean Validation, `CourseSeeder`, stateless JWT RBAC (`ADMIN` writes / public reads), CORS, and unit + MockMvc tests. | **Completed** |
| **6** | **Enrollment Service (`8083`) & Cross-Service Hardening** | Implement student course enrollment, duplicate prevention (`UNIQUE(student_id, course_id)`), `RestClient` calls to Course Service (`3s`/`5s` timeouts, graceful read fallback), stateless JWT RBAC + student ownership checks, CORS, and standardized error payloads (`400`/`401`/`403`/`404`/`409`/`503`). | **Completed** |
| **7** | **Frontend Foundation (`5173`)** | Scaffold React (Vite) app, routing, auth context/JWT storage, and API client setup (`7A`), plus full Course Catalog, Course Details + Enrollment, My Enrollments, and Admin CRUD views (`7B`). | **Completed** |
| **8** | **Frontend Feature Polish & UX Verification** | End-to-end UI polish, edge-case validation, and multi-role browser checks against live backend services. | Pending |
| **9** | **End-to-End Integration & Testing** | Verify backend unit/integration tests, API contract tests, and UI flows; archive outputs in `docs/test-results/` and `docs/screenshots/`. | Pending |
| **10** | **Final Review & Documentation Wrap-Up** | Finalize `README.md`, interview prep Q&A, learning notes, and release checklist. | Pending |
