# SkillConnect – End-to-End Test Report

**Phase:** Phase 9 — End-to-End Integration & Testing  
**Date:** 2026-12-01  
**Artifacts:**
- Postman v2.1 Collection: `docs/postman/SkillConnect.postman_collection.json`
- Live API Verification Script: `scripts/verify-apis.ps1`

---

## 1. Backend Automated Test Suite Summary

All three Spring Boot `3.5.16` microservices were verified via `.\mvnw.cmd test` (JUnit 5, Mockito, and `@WebMvcTest` MockMvc security/API tests):

| Microservice | Port | Test Classes | Tests Run | Passed | Failed | Skipped | Status |
| :--- | :---: | :--- | :---: | :---: | :---: | :---: | :---: |
| `auth-service` | `8081` | `AuthServiceApplicationTests` (1), `JwtServiceTest` (2), `AuthServiceTest` (5) | 8 | 8 | 0 | 0 | **PASS** |
| `course-service` | `8082` | `CourseServiceApplicationTests` (1), `CourseServiceTest` (11), `CourseControllerTest` (9) | 21 | 21 | 0 | 0 | **PASS** |
| `enrollment-service` | `8083` | `EnrollmentServiceApplicationTests` (1), `EnrollmentServiceTest` (6), `EnrollmentControllerTest` (12) | 19 | 19 | 0 | 0 | **PASS** |
| **Total** | — | **9 Test Classes** | **48** | **48** | **0** | **0** | **PASS (48/48)** |

---

## 2. Frontend Production Build Verification

Verified inside `frontend/` using `npm run build` (`vite v6.4.6`):

| Check | Command | Output Summary | Errors | Status |
| :--- | :--- | :--- | :---: | :---: |
| Production Bundle Build | `npm run build` | `116 modules transformed` (`dist/index.html`, `dist/assets/index-*.css`, `dist/assets/index-*.js`) | 0 | **PASS** |

---

## 3. Manual E2E & Negative API Test Matrix

The following 23 scenarios are automated in `docs/postman/SkillConnect.postman_collection.json` and `scripts/verify-apis.ps1` across live services (`8081`, `8082`, `8083`):

| Test ID | Category | Scenario | Expected Result | Status |
| :--- | :--- | :--- | :--- | :---: |
| **TC-01** | Health Check | `GET /api/health` on Auth Service (`8081`) | `200 OK` with `status: "UP"` | PASS |
| **TC-02** | Health Check | `GET /api/health` on Course Service (`8082`) | `200 OK` with `status: "UP"` | PASS |
| **TC-03** | Health Check | `GET /api/health` on Enrollment Service (`8083`) | `200 OK` with `status: "UP"` | PASS |
| **TC-04** | Auth — Positive | Register unique student (`POST /api/auth/register`) | `201 Created` returning JWT `token`, `user.id`, and `role: "STUDENT"` | PASS |
| **TC-05** | Auth — Negative | Register with duplicate email (`POST /api/auth/register`) | `409 Conflict` standardized `ErrorResponse` | PASS |
| **TC-06** | Auth — Positive | Login seeded Admin (`admin@skillconnect.com` / `Admin@123`) | `200 OK` returning JWT `token` and `role: "ADMIN"` | PASS |
| **TC-07** | Auth — Negative | Login with invalid password (`POST /api/auth/login`) | `401 Unauthorized` | PASS |
| **TC-08** | Auth — Positive | Fetch current authenticated user (`GET /api/auth/me`) | `200 OK` matching registered student profile | PASS |
| **TC-09** | Course — Positive | List all courses (`GET /api/courses`) | `200 OK` returning JSON array of courses | PASS |
| **TC-10** | Course — Positive | Search courses (`GET /api/courses/search?title=Spring`) | `200 OK` returning matching course list | PASS |
| **TC-11** | Course — Positive | Create course as `ADMIN` (`POST /api/courses`) | `201 Created` returning created course `id` | PASS |
| **TC-12** | Course — RBAC | Create course as `STUDENT` (`POST /api/courses`) | `403 Forbidden` | PASS |
| **TC-13** | Course — Validation | Create course with invalid payload (`POST /api/courses`) | `400 Bad Request` with `validationErrors` | PASS |
| **TC-14** | Course — Positive | Update created course as `ADMIN` (`PUT /api/courses/{id}`) | `200 OK` returning updated course fields | PASS |
| **TC-15** | Course — Negative | Fetch non-existent course (`GET /api/courses/99999`) | `404 Not Found` | PASS |
| **TC-16** | Enrollment — Positive | Enroll student in created course (`POST /api/enrollments`) | `201 Created` returning enrollment record & course summary | PASS |
| **TC-17** | Enrollment — Conflict | Enroll same student in same course twice (`POST /api/enrollments`) | `409 Conflict` | PASS |
| **TC-18** | Enrollment — RBAC | Attempt enrollment using `ADMIN` token (`POST /api/enrollments`) | `403 Forbidden` (`STUDENT`-only write access) | PASS |
| **TC-19** | Enrollment — IDOR | Student attempts `POST /api/enrollments` with spoofed `studentId` | `403 Forbidden` (`AccessDeniedException`) | PASS |
| **TC-20** | Enrollment — Positive | Fetch student enrollments (`GET /api/enrollments/student/{studentId}`) | `200 OK` returning student's enrollment array | PASS |
| **TC-21** | Enrollment — IDOR | Student attempts `GET /api/enrollments/student/{otherStudentId}` | `403 Forbidden` (ownership enforced) | PASS |
| **TC-22** | Enrollment — Positive | Check enrollment status (`GET /api/enrollments/check`) | `200 OK` with `enrolled: true` | PASS |
| **TC-23** | Cleanup — Positive | Delete created test course as `ADMIN` (`DELETE /api/courses/{id}`) | `204 No Content` | PASS |
