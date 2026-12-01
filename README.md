# SkillConnect – Online Training and Course Enrollment Platform

> **Status:** Phase 1 Initialized (Repository Structure & Core Documentation Only — No application code has been generated yet.)

SkillConnect is a monorepo-based online training and course enrollment platform built with a 3-microservice Spring Boot backend, a React frontend, and a Database-per-Service MySQL architecture.

## Tech Stack Summary

| Layer | Technology |
| :--- | :--- |
| **Backend Services** | Java, Spring Boot (Auth, Course, Enrollment), Maven |
| **Inter-Service Communication** | Spring `RestClient` (Enrollment Service → Course Service) |
| **Security** | Stateless JWT Authentication, BCrypt Password Hashing, Role-Based Access Control |
| **Frontend** | React (Vite) |
| **Database** | MySQL (Database-per-Service: `skillconnect_auth_db`, `skillconnect_course_db`, `skillconnect_enrollment_db`) |

## Service Ports

| Component | Port |
| :--- | :--- |
| `auth-service` | `8081` |
| `course-service` | `8082` |
| `enrollment-service` | `8083` |
| `frontend` (React / Vite) | `5173` |

## Repository Layout

```text
skillconnect/
├── backend/
│   ├── auth-service/          # Authentication & user management microservice (port 8081)
│   ├── course-service/        # Course catalog & management microservice (port 8082)
│   └── enrollment-service/    # Student enrollment microservice (port 8083)
├── frontend/                  # React (Vite) web application (port 5173)
├── database/                  # SQL schema & seed scripts (planned)
├── docs/                      # Living project documentation
│   ├── ARCHITECTURE.md
│   ├── API_DOCUMENTATION.md
│   ├── DATABASE_DESIGN.md
│   ├── IMPLEMENTATION_PROGRESS.md
│   ├── INTERVIEW_PREPARATION.md
│   ├── LEARNING_NOTES.md
│   ├── PROJECT_ROADMAP.md
│   ├── screenshots/
│   └── test-results/
├── .gitignore
└── README.md
```

## Documentation

- [Project Roadmap](docs/PROJECT_ROADMAP.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Database Design](docs/DATABASE_DESIGN.md)
- [API Documentation](docs/API_DOCUMENTATION.md)
- [Implementation Progress](docs/IMPLEMENTATION_PROGRESS.md)
- [Learning Notes](docs/LEARNING_NOTES.md)
- [Interview Preparation](docs/INTERVIEW_PREPARATION.md)
