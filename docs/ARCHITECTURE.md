# SkillConnect – System Architecture

> **Implementation Status:** Implemented & Verified (Phases 1–10 Completed). All 3 Spring Boot `3.5.16` microservices (`8081`, `8082`, `8083`), the React + Vite frontend (`5173`), and MySQL `9.6` schemas (`3306`) are implemented and documented.

## 1. High-Level Architecture

SkillConnect uses a **3-microservice backend** paired with a **React single-page application** and a **Database-per-Service** persistence model on local MySQL.

```text
+-------------------------------------------------------------------+
|                   Frontend (React / Vite :5173)                   |
+-------------------------------------------------------------------+
         |                        |                        |
         | /api/auth/**           | /api/courses/**        | /api/enrollments/**
         v                        v                        v
+------------------+     +------------------+     +----------------------+
|   Auth Service   |     |  Course Service  |     |  Enrollment Service  |
|      :8081       |     |      :8082       |<----|        :8083         |
+------------------+     +------------------+     +----------------------+
         |                        |     RestClient         |
         v                        v     (HTTP/JSON)        v
+------------------+     +------------------+     +----------------------+
|skillconnect_auth |     |skillconnect_     |     |skillconnect_         |
|      _db         |     |   course_db      |     |   enrollment_db      |
+------------------+     +------------------+     +----------------------+
```

## 2. Service & Component Responsibilities

| Component | Port | Responsibility |
| :--- | :---: | :--- |
| **Auth Service** | `8081` | User registration, login, BCrypt password hashing, and stateless JWT token generation. |
| **Course Service** | `8082` | Course catalog management (create, read, update, delete) and role-restricted mutations. |
| **Enrollment Service** | `8083` | Student enrollment lifecycle, duplicate enrollment prevention, and synchronous course verification via Spring `RestClient`. |
| **Frontend (React)** | `5173` | User interface for authentication, browsing courses, managing courses, and viewing/managing enrollments. |

## 3. Cross-Cutting Design Decisions

- **Stateless JWT Authentication:** Auth Service issues signed JWTs containing user identity and role claims. Course Service and Enrollment Service validate JWTs statelessly without calling Auth Service on every request.
- **Password Security:** Passwords are hashed using **BCrypt** before storage in `skillconnect_auth_db`.
- **Inter-Service Communication:** Enrollment Service communicates synchronously with Course Service using Spring **`RestClient`** to verify course existence/availability before creating an enrollment. If Course Service is unavailable, Enrollment Service returns `503 Service Unavailable`.
- **Database-per-Service:** Each microservice owns its dedicated MySQL schema (`skillconnect_auth_db`, `skillconnect_course_db`, `skillconnect_enrollment_db`). Cross-service references use logical IDs (e.g., `student_id`, `course_id`) rather than cross-database foreign keys.

## 4. Official Wipro Requirements vs. Architectural Choices

| Category | Item | Classification | Rationale |
| :--- | :--- | :--- | :--- |
| **Core Scope** | 3-Microservice Backend (Auth, Course, Enrollment) | Official Wipro Requirement | Matches required functional separation for user auth, course catalog, and enrollment workflows. |
| **Core Scope** | React Frontend + MySQL Persistence | Official Wipro Requirement | Standard full-stack delivery target for the training platform. |
| **Core Scope** | Stateless JWT + BCrypt + Role-Based Access | Official Wipro Requirement | Required for secure authentication and role separation (`STUDENT`, `INSTRUCTOR`/`ADMIN`). |
| **Architectural Choice** | Direct Service Ports (`8081`, `8082`, `8083`) without API Gateway | Intentional Omission (Architectural Choice) | Keeps local development, debugging, and testing simple within Wipro project scope. |
| **Architectural Choice** | Static Service URLs without Eureka Service Discovery | Intentional Omission (Architectural Choice) | Avoids unnecessary infrastructure overhead for a fixed 3-service local topology. |
| **Architectural Choice** | Synchronous `RestClient` without Kafka/Event Broker | Intentional Omission (Architectural Choice) | Enrollment verification needs immediate synchronous feedback (`404`/`503`) rather than eventual consistency. |
| **Architectural Choice** | Monorepo Layout (`backend/`, `frontend/`, `database/`, `docs/`) | Architectural Choice | Simplifies version control, shared documentation, and single-workspace onboarding. |
