-- =============================================================================
-- SkillConnect – Master MySQL Database Initialization Script
-- Idempotent setup for all 3 Database-per-Service schemas and tables.
-- Target: MySQL 9.6+ (UTF8MB4, InnoDB)
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. Auth Service Database (skillconnect_auth_db)
-- -----------------------------------------------------------------------------
CREATE DATABASE IF NOT EXISTS skillconnect_auth_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE skillconnect_auth_db;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 2. Course Service Database (skillconnect_course_db)
-- -----------------------------------------------------------------------------
CREATE DATABASE IF NOT EXISTS skillconnect_course_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE skillconnect_course_db;

CREATE TABLE IF NOT EXISTS courses (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    category VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    duration VARCHAR(50) NOT NULL,
    trainer VARCHAR(100) NOT NULL,
    fee DECIMAL(10,2) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 3. Enrollment Service Database (skillconnect_enrollment_db)
-- -----------------------------------------------------------------------------
CREATE DATABASE IF NOT EXISTS skillconnect_enrollment_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE skillconnect_enrollment_db;

-- NOTE (Database-per-Service Pattern):
-- student_id and course_id are intentionally stored as logical references
-- (plain BIGINT columns) rather than cross-schema SQL FOREIGN KEY constraints.
-- Each microservice owns its own database schema; cross-service integrity
-- is enforced at the application/API layer (e.g., RestClient verification
-- against course-service and authenticated JWT claims from auth-service).
CREATE TABLE IF NOT EXISTS enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    enrollment_date DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    status VARCHAR(30) NOT NULL,
    CONSTRAINT uk_student_course UNIQUE (student_id, course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
