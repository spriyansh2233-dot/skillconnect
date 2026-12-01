# SkillConnect – Database Design

> **Implementation Status:** Implemented & Verified (Phases 3–10 Completed). Master MySQL initialization script ([database/init-databases.sql](../database/init-databases.sql)) and JPA entities are aligned with `spring.jpa.hibernate.ddl-auto=validate` across all three services.

SkillConnect follows the **Database-per-Service** pattern on a local MySQL instance. Each microservice has exclusive ownership of its own schema, with **no cross-database foreign keys**; relationships across service boundaries are maintained via logical IDs.

## 1. Schemas Overview

| Microservice | MySQL Schema | Primary Table |
| :--- | :--- | :--- |
| `auth-service` (`8081`) | `skillconnect_auth_db` | `users` |
| `course-service` (`8082`) | `skillconnect_course_db` | `courses` |
| `enrollment-service` (`8083`) | `skillconnect_enrollment_db` | `enrollments` |

## 2. Logical ER Diagram (ASCII)

```text
+----------------------------------+
|     skillconnect_auth_db         |
|  +----------------------------+  |
|  |           users            |  |
|  +----------------------------+  |
|  | PK id (BIGINT)             |  |
|  |    full_name (VARCHAR)     |  |
|  | UQ email (VARCHAR)         |  |
|  |    password (VARCHAR)      |  |
|  |    role (VARCHAR)          |  |
|  |    created_at (DATETIME(6))|  |
|  +----------------------------+  |
+----------------------------------+
                 :
                 : logical reference (student_id)
                 v
+----------------------------------+       +-------------------------------------+
|    skillconnect_course_db        |       |     skillconnect_enrollment_db      |
|  +----------------------------+  |       |  +-------------------------------+  |
|  |          courses           |  |       |  |          enrollments          |  |
|  +----------------------------+  |       |  +-------------------------------+  |
|  | PK id (BIGINT)             |  |< - - -|  | PK id (BIGINT)                |  |
|  |    title (VARCHAR)         |  |logical|  |    student_id (BIGINT)        |  |
|  |    category (VARCHAR)      |  |  ref  |  |    course_id (BIGINT)         |  |
|  |    description (TEXT)      |  |(course|  |    enrollment_date            |  |
|  |    duration (VARCHAR)      |  |  _id) |  |      (DATETIME(6))            |  |
|  |    trainer (VARCHAR)       |  |       |  |    status (VARCHAR)           |  |
|  |    fee (DECIMAL(10,2))     |  |       |  | UQ (student_id, course_id)    |  |
|  |    created_at (DATETIME(6))|  |       |  +-------------------------------+  |
|  |    updated_at (DATETIME(6))|  |       +-------------------------------------+
|  +----------------------------+  |
+----------------------------------+
```

## 3. Table Specifications (Aligned with `database/init-databases.sql`)

### 3.1 `skillconnect_auth_db.users`

| Column | SQL Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `NOT NULL AUTO_INCREMENT PRIMARY KEY` | Unique user identifier |
| `full_name` | `VARCHAR(100)` | `NOT NULL` | Display name |
| `email` | `VARCHAR(150)` | `NOT NULL`, `CONSTRAINT uk_users_email UNIQUE (email)` | Login identifier |
| `password` | `VARCHAR(255)` | `NOT NULL` | BCrypt-hashed password |
| `role` | `VARCHAR(20)` | `NOT NULL` | `STUDENT` or `ADMIN` |
| `created_at` | `DATETIME(6)` | `NOT NULL DEFAULT CURRENT_TIMESTAMP(6)` | Record creation timestamp |

### 3.2 `skillconnect_course_db.courses`

| Column | SQL Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `NOT NULL AUTO_INCREMENT PRIMARY KEY` | Unique course identifier |
| `title` | `VARCHAR(150)` | `NOT NULL` | Course title |
| `category` | `VARCHAR(100)` | `NOT NULL` | Subject category |
| `description` | `TEXT` | `NOT NULL` | Detailed course summary |
| `duration` | `VARCHAR(50)` | `NOT NULL` | Course duration (e.g., `8 Weeks`) |
| `trainer` | `VARCHAR(100)` | `NOT NULL` | Trainer / instructor name |
| `fee` | `DECIMAL(10,2)` | `NOT NULL` | Course enrollment fee |
| `created_at` | `DATETIME(6)` | `NOT NULL DEFAULT CURRENT_TIMESTAMP(6)` | Record creation timestamp |
| `updated_at` | `DATETIME(6)` | `NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)` | Last update timestamp |

### 3.3 `skillconnect_enrollment_db.enrollments`

| Column | SQL Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `NOT NULL AUTO_INCREMENT PRIMARY KEY` | Unique enrollment identifier |
| `student_id` | `BIGINT` | `NOT NULL` | Logical reference to `users.id` |
| `course_id` | `BIGINT` | `NOT NULL` | Logical reference to `courses.id` |
| `enrollment_date` | `DATETIME(6)` | `NOT NULL DEFAULT CURRENT_TIMESTAMP(6)` | Enrollment timestamp |
| `status` | `VARCHAR(30)` | `NOT NULL` | `ENROLLED` or `CANCELLED` |
| **Composite Constraint** | `UNIQUE (student_id, course_id)` | `CONSTRAINT uk_student_course UNIQUE (student_id, course_id)` | Prevents duplicate enrollment in the same course |
