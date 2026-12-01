# SkillConnect – REST API Documentation (Contract)

> **Implementation Status:** Implemented & Verified (Phases 4–10 Completed). Auth Service (`8081`), Course Service (`8082`), and Enrollment Service (`8083`) REST contracts are verified via 48 backend tests, [`SkillConnect.postman_collection.json`](postman/SkillConnect.postman_collection.json), [`scripts/verify-apis.ps1`](../scripts/verify-apis.ps1), and [`TEST_REPORT.md`](test-results/TEST_REPORT.md).

## Standard HTTP Status Codes

| Status Code | Meaning | Usage in SkillConnect |
| :---: | :--- | :--- |
| `200` | OK | Successful `GET` or `PUT`/`PATCH` request |
| `201` | Created | Successful resource creation (`POST` register, create course, enroll) |
| `204` | No Content | Successful `DELETE` or cancellation with no response body |
| `400` | Bad Request | Validation failure, malformed JSON, or invalid field values |
| `401` | Unauthorized | Missing, expired, or invalid JWT, or invalid login credentials |
| `403` | Forbidden | Authenticated user lacks the required role or ownership |
| `404` | Not Found | Requested user, course, or enrollment does not exist |
| `409` | Conflict | Duplicate email on registration or duplicate `(student_id, course_id)` enrollment |
| `503` | Service Unavailable | Downstream service (e.g., Course Service) unreachable from Enrollment Service |

---

## 1. Auth Service (`http://localhost:8081`) — *Implemented (Phase 4)*

| Method | Endpoint | Allowed Roles | Request JSON Fields | Response JSON Fields | Status Codes |
| :---: | :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Public | `fullName`, `email`, `password` *(always creates `STUDENT`)* | `token`, `tokenType` (`"Bearer"`), `expiresInMs`, `user` (`id`, `fullName`, `email`, `role`, `createdAt`) | `201`, `400`, `409` |
| `POST` | `/api/auth/login` | Public | `email`, `password` | `token`, `tokenType` (`"Bearer"`), `expiresInMs`, `user` (`id`, `fullName`, `email`, `role`, `createdAt`) | `200`, `400`, `401` |
| `GET` | `/api/auth/me` | Authenticated (`STUDENT`, `ADMIN`) | — | `id`, `fullName`, `email`, `role`, `createdAt` | `200`, `401` |
| `GET` | `/api/health` | Public | — | `service`, `status` | `200` |

**Standard Error Payload (`ErrorResponse`):**
`{ "timestamp", "status", "error", "message", "path", "validationErrors" }`

---

## 2. Course Service (`http://localhost:8082`) — *Implemented (Phase 5)*

| Method | Endpoint | Allowed Roles | Request JSON Fields | Response JSON Fields | Status Codes |
| :---: | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/courses` | Public | — | Array of `id`, `title`, `category`, `description`, `duration`, `trainer`, `fee`, `createdAt`, `updatedAt` | `200` |
| `GET` | `/api/courses/search` | Public | — *(optional query params: `title`, `category`)* | Array of `id`, `title`, `category`, `description`, `duration`, `trainer`, `fee`, `createdAt`, `updatedAt` | `200` |
| `GET` | `/api/courses/{id}` | Public | — | `id`, `title`, `category`, `description`, `duration`, `trainer`, `fee`, `createdAt`, `updatedAt` | `200`, `400`, `404` |
| `POST` | `/api/courses` | `ADMIN` | `title`, `category`, `description`, `duration`, `trainer`, `fee` | `id`, `title`, `category`, `description`, `duration`, `trainer`, `fee`, `createdAt`, `updatedAt` | `201`, `400`, `401`, `403` |
| `PUT` | `/api/courses/{id}` | `ADMIN` | `title`, `category`, `description`, `duration`, `trainer`, `fee` | `id`, `title`, `category`, `description`, `duration`, `trainer`, `fee`, `createdAt`, `updatedAt` | `200`, `400`, `401`, `403`, `404` |
| `DELETE` | `/api/courses/{id}` | `ADMIN` | — | — | `204`, `400`, `401`, `403`, `404` |
| `GET` | `/api/health` | Public | — | `service`, `status` | `200` |

**Standard Error Payload (`ApiErrorResponse`):**
`{ "timestamp", "status", "error", "message", "path", "validationErrors" }`

---

## 3. Enrollment Service (`http://localhost:8083`) — *Implemented (Phase 6)*

| Method | Endpoint | Allowed Roles | Request JSON / Query Params | Response JSON Fields | Status Codes |
| :---: | :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/enrollments` | `STUDENT` *(self only)* | `courseId` *(required)*, `studentId` *(optional; if provided, must match JWT `userId`)* | `id`, `studentId`, `courseId`, `enrollmentDate`, `status`, `course` (`CourseSummaryDto`, nullable) | `201`, `400`, `401`, `403`, `404`, `409`, `503` |
| `GET` | `/api/enrollments/student/{studentId}` | `STUDENT` *(owner)*, `ADMIN` | — | Array of `id`, `studentId`, `courseId`, `enrollmentDate`, `status`, `course` (`CourseSummaryDto`, nullable) | `200`, `400`, `401`, `403` |
| `GET` | `/api/enrollments/check` | `STUDENT` *(owner)*, `ADMIN` | Query params: `studentId`, `courseId` | `studentId`, `courseId`, `enrolled` | `200`, `400`, `401`, `403` |
| `GET` | `/api/health` | Public | — | `service`, `status` | `200` |

**Standard Error Payload (`ApiErrorResponse`):**
`{ "timestamp", "status", "error", "message", "path", "validationErrors" }`
