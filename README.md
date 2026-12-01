# SkillConnect – Online Training and Course Enrollment Platform

> **Status:** All 10 Phases Completed — Full-Stack Microservices Platform Implemented & Verified

SkillConnect is a monorepo-based online training and course enrollment platform built with **React + Vite**, **Java 21**, **Spring Boot 3.5.16**, **Maven 3.9.9**, and **MySQL 9.6**. It implements a **Database-per-Service** microservices architecture where authentication, course catalog management, and student enrollments run as independent services backed by dedicated MySQL schemas, stateless HS256 JWT security, and synchronous inter-service verification via Spring `RestClient`.

---

## Architecture & Services

```text
+-------------------------------------------------------------------------+
|                    Frontend SPA (React 19 / Vite :5173)                 |
|         Axios Clients + AuthContext + Role-Aware Protected Routes       |
+-------------------------------------------------------------------------+
         |                          |                           |
         | /api/auth/**             | /api/courses/**           | /api/enrollments/**
         v                          v                           v
+-------------------+     +-------------------+     +-----------------------+
|   auth-service    |     |  course-service   |     |  enrollment-service   |
|       :8081       |     |       :8082       |<----|         :8083         |
+-------------------+     +-------------------+     +-----------------------+
         |                          |      RestClient           |
         |                          |      (HTTP/JSON,          |
         |                          |      3s/5s timeouts)      |
         v                          v                           v
+-------------------+     +-------------------+     +-----------------------+
| skillconnect_     |     | skillconnect_     |     | skillconnect_         |
|   auth_db         |     |   course_db       |     |   enrollment_db       |
|  (MySQL :3306)    |     |  (MySQL :3306)    |     |    (MySQL :3306)      |
+-------------------+     +-------------------+     +-----------------------+
```

### Service & Port Summary

| Component | Port | Database / Runtime | Key Responsibilities |
| :--- | :---: | :--- | :--- |
| **MySQL 9.6** | `3306` | `skillconnect_auth_db`, `skillconnect_course_db`, `skillconnect_enrollment_db` | Dedicated schema per microservice (`utf8mb4`, `InnoDB`, `ddl-auto=validate`) with no cross-schema foreign keys. |
| **`auth-service`** | `8081` | Java 21 / Spring Boot `3.5.16` | User registration (`STUDENT`), login, `/api/auth/me`, BCrypt password hashing, HS256 JWT generation, and idempotent `AdminSeeder`. |
| **`course-service`** | `8082` | Java 21 / Spring Boot `3.5.16` | Course CRUD (`/api/courses`), case-insensitive JPQL search (`/api/courses/search`), `CourseSeeder` (5 sample courses), and stateless JWT `ADMIN` write RBAC. |
| **`enrollment-service`** | `8083` | Java 21 / Spring Boot `3.5.16` | Student course enrollment, duplicate prevention (`UNIQUE(student_id, course_id)`), synchronous `RestClient` course verification against `course-service` (with graceful read fallback), and IDOR ownership enforcement. |
| **`frontend`** | `5173` | React `19.0.0` / Vite `6.1.0` | Public course catalog & search, course details & enrollment, student "My Enrollments" view, and Admin course management dashboard. |

---

## Tech Stack

- **Backend:** Java 21 LTS, Spring Boot `3.5.16` (Web, Data JPA, Validation, Security), Apache Maven Wrapper (`3.9.9`), JJWT `0.12.6` (HS256)
- **Inter-Service Communication:** Spring `RestClient` (`3s` connect / `5s` read timeouts)
- **Database:** MySQL `9.6` (`mysql-connector-j`)
- **Frontend:** React 19, Vite, React Router DOM 7, Axios
- **Testing & Verification:** JUnit 5, Mockito, Spring `@WebMvcTest` MockMvc, Postman v2.1 Collection, PowerShell Live API Verification Script

---

## Repository Layout

```text
skillconnect/
├── backend/
│   ├── auth-service/          # Auth & user management microservice (port 8081)
│   ├── course-service/        # Course catalog & management microservice (port 8082)
│   └── enrollment-service/    # Student enrollment microservice (port 8083)
├── frontend/                  # React + Vite web application (port 5173)
├── database/
│   └── init-databases.sql     # Master idempotent MySQL schema & table script
├── scripts/
│   └── verify-apis.ps1        # Live 23-check E2E API, RBAC & IDOR verification script
├── docs/
│   ├── ARCHITECTURE.md
│   ├── API_DOCUMENTATION.md
│   ├── DATABASE_DESIGN.md
│   ├── IMPLEMENTATION_PROGRESS.md
│   ├── INTERVIEW_PREPARATION.md
│   ├── LEARNING_NOTES.md
│   ├── PROJECT_ROADMAP.md
│   ├── postman/
│   │   └── SkillConnect.postman_collection.json
│   ├── screenshots/           # UI & verification screenshot archive
│   └── test-results/
│       └── TEST_REPORT.md     # Automated & live E2E test summary
├── .gitignore
└── README.md
```

---

## Getting Started

### 1. Prerequisites

- **Java 21** (JDK 21 LTS)
- **Maven Wrapper** (`mvnw` / `mvnw.cmd` included in each backend service, pinned to Maven `3.9.9`)
- **Node.js & npm** (Node 20+ / npm 10+ recommended)
- **MySQL 9.6** running locally on port `3306`

### 2. Initialize MySQL Databases

Run the idempotent master SQL script to create `skillconnect_auth_db`, `skillconnect_course_db`, `skillconnect_enrollment_db`, and their tables (`users`, `courses`, `enrollments`):

```powershell
mysql -u root -p < database/init-databases.sql
```

*(All three services run with `spring.jpa.hibernate.ddl-auto=validate`, so the MySQL schemas must be initialized before starting the services.)*

### 3. Configure Environment Variables

Each Spring Boot service reads runtime configuration from environment variables with local-dev fallbacks defined in `application.properties`:

| Variable | Services | Default (Local Dev) | Purpose |
| :--- | :--- | :--- | :--- |
| `DB_PASSWORD` | All 3 backend services | *(empty string)* | MySQL password for `DB_USERNAME` (defaults to `root`). Set this to match your local MySQL root password. |
| `JWT_SECRET` | All 3 backend services | Base64 local-dev secret | Shared Base64-encoded 256-bit HMAC key used to sign (`auth-service`) and statelessly verify (`course-service`, `enrollment-service`) HS256 JWTs. Must be identical across all 3 services. |
| `CORS_ALLOWED_ORIGINS` | All 3 backend services | `http://localhost:5173` | Allowed frontend origin(s) for browser CORS requests. |
| `COURSE_SERVICE_BASE_URL` | `enrollment-service` | `http://localhost:8082` | Base URL used by `RestClient` to verify courses and enrich enrollment reads. |

Frontend environment configuration (`frontend/.env`, copied from [`frontend/.env.example`](frontend/.env.example)):

```env
VITE_AUTH_API_URL=http://localhost:8081
VITE_COURSE_API_URL=http://localhost:8082
VITE_ENROLLMENT_API_URL=http://localhost:8083
```

Example PowerShell session environment setup (run in each terminal before starting a backend service, or set in your shell/IDE):

```powershell
$env:DB_PASSWORD = "your_mysql_password"
$env:JWT_SECRET = "c2tpbGxjb25uZWN0LXNlY3JldC1rZXktZm9yLWxvY2FsLWRldi1vbmx5LTI1Ni1iaXRzLXNlY3VyZQ=="
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5173"
$env:COURSE_SERVICE_BASE_URL = "http://localhost:8082"
```

### 4. Start All Microservices and the Frontend

Open four separate terminals from the repository root:

**Terminal 1 — Auth Service (`8081`):**
```powershell
cd backend/auth-service
.\mvnw.cmd spring-boot:run
```

**Terminal 2 — Course Service (`8082`):**
```powershell
cd backend/course-service
.\mvnw.cmd spring-boot:run
```

**Terminal 3 — Enrollment Service (`8083`):**
```powershell
cd backend/enrollment-service
.\mvnw.cmd spring-boot:run
```

**Terminal 4 — React Frontend (`5173`):**
```powershell
cd frontend
Copy-Item .env.example .env -ErrorAction SilentlyContinue
npm install
npm run dev
```

Once all services are running, open **`http://localhost:5173`** in your browser.

---

## Default Seeded Accounts & Registration Flow

- **Seeded Admin Account (`AdminSeeder`):** On `auth-service` startup, an `ADMIN` account is idempotently created if not already present:
  - **Email:** `admin@skillconnect.com`
  - **Password:** `Admin@123`
  *(Configurable via `ADMIN_EMAIL` and `ADMIN_PASSWORD` environment variables.)*
- **Seeded Courses (`CourseSeeder`):** On `course-service` startup, 5 sample SkillConnect courses are inserted if the `courses` table is empty.
- **Public Student Registration:** New users signing up through the UI (`/register`) or `POST /api/auth/register` are **always** assigned the `STUDENT` role server-side (`RegisterRequest` intentionally excludes `role` to prevent privilege escalation) and receive a JWT immediately upon registration.

---

## Testing & Verification Summary

All automated unit/MockMvc suites, frontend builds, and live API contract checks are documented in [`docs/test-results/TEST_REPORT.md`](docs/test-results/TEST_REPORT.md):

- **Backend Maven Tests — `48 / 48` Passing:**
  - `auth-service`: **`8 / 8`** (`AuthServiceApplicationTests`, `JwtServiceTest`, `AuthServiceTest`)
  - `course-service`: **`21 / 21`** (`CourseServiceApplicationTests`, `CourseServiceTest`, `CourseControllerTest`)
  - `enrollment-service`: **`19 / 19`** (`EnrollmentServiceApplicationTests`, `EnrollmentServiceTest`, `EnrollmentControllerTest`)

  Run each service's test suite independently:
  ```powershell
  cd backend/auth-service && .\mvnw.cmd test
  cd backend/course-service && .\mvnw.cmd test
  cd backend/enrollment-service && .\mvnw.cmd test
  ```

- **Frontend Production Build:**
  ```powershell
  cd frontend
  npm run build
  ```
  Verified clean Vite production bundle (`116 modules transformed`, `0` errors).

- **Live End-to-End API Verification (`23` scenarios):**
  - **PowerShell Runner:** [`scripts/verify-apis.ps1`](scripts/verify-apis.ps1) exercises health checks, student registration, duplicate conflict (`409`), admin login, invalid login (`401`), `/api/auth/me`, course search, `ADMIN` CRUD, `STUDENT` RBAC denial (`403`), Bean Validation (`400`), missing resource (`404`), enrollment & duplicate enrollment (`409`), `ADMIN` enrollment denial (`403`), IDOR spoofing/read protection (`403`), and automatic test-course cleanup (`204`):
    ```powershell
    .\scripts\verify-apis.ps1
    ```
  - **Postman v2.1 Collection:** Import [`docs/postman/SkillConnect.postman_collection.json`](docs/postman/SkillConnect.postman_collection.json) into Postman and execute with Collection Runner across all 4 folders (`1. Auth Service (8081)`, `2. Course Service (8082)`, `3. Enrollment Service (8083)`, `4. Cleanup`).

---

## Screenshots

UI and verification screenshots can be archived under [`docs/screenshots/`](docs/screenshots/). Recommended capture filenames:

| Filename | Description |
| :--- | :--- |
| `docs/screenshots/01-courses-catalog.png` | Public Course Catalog (`/courses`) with category filter and title search |
| `docs/screenshots/02-course-details-enroll.png` | Course Details view (`/courses/:id`) with Student `Enroll Now` / `Already Enrolled` state |
| `docs/screenshots/03-my-enrollments.png` | Student My Enrollments view (`/my-enrollments`) with enriched course metadata |
| `docs/screenshots/04-admin-dashboard.png` | Admin Course Management Dashboard (`/admin/courses`) with Add/Edit form and inline delete confirmation |
| `docs/screenshots/05-api-verification.png` | Output from `scripts/verify-apis.ps1` or Postman Collection Runner passing all 23 checks |

---

## Documentation Index

- [Project Roadmap](docs/PROJECT_ROADMAP.md)
- [System Architecture](docs/ARCHITECTURE.md)
- [Database Design](docs/DATABASE_DESIGN.md)
- [REST API Documentation](docs/API_DOCUMENTATION.md)
- [Implementation Progress](docs/IMPLEMENTATION_PROGRESS.md)
- [Test Report](docs/test-results/TEST_REPORT.md)
- [Learning Notes](docs/LEARNING_NOTES.md)
- [Interview Preparation Q&A](docs/INTERVIEW_PREPARATION.md)
