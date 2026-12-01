package com.skillconnect.course.config;

import com.skillconnect.course.entity.Course;
import com.skillconnect.course.repository.CourseRepository;
import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CourseSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CourseSeeder.class);

    private final CourseRepository courseRepository;
    private final boolean seedEnabled;

    public CourseSeeder(
            CourseRepository courseRepository,
            @Value("${app.course.seed.enabled:true}") boolean seedEnabled
    ) {
        this.courseRepository = courseRepository;
        this.seedEnabled = seedEnabled;
    }

    @Override
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }

        if (courseRepository.count() > 0) {
            log.info("Course table already populated; skipping sample course seeding");
            return;
        }

        List<Course> sampleCourses = List.of(
                new Course(
                        "Spring Boot Microservices Mastery",
                        "Backend Development",
                        "Build production-ready REST APIs and microservices using Java 21, Spring Boot 3, Spring Data JPA, and MySQL.",
                        "8 Weeks",
                        "Ananya Iyer",
                        new BigDecimal("4999.00")
                ),
                new Course(
                        "Full-Stack React & TypeScript",
                        "Frontend Development",
                        "Design scalable single-page web applications with React, TypeScript, state management, and modern component testing.",
                        "6 Weeks",
                        "Rohan Kulkarni",
                        new BigDecimal("4499.00")
                ),
                new Course(
                        "Docker, Kubernetes & CI/CD Pipelines",
                        "DevOps & Cloud",
                        "Containerize microservices with Docker, orchestrate deployments on Kubernetes, and automate delivery with GitHub Actions.",
                        "5 Weeks",
                        "Vikram Nair",
                        new BigDecimal("5499.00")
                ),
                new Course(
                        "SQL Performance Tuning & Data Modeling",
                        "Database Engineering",
                        "Master relational schema design, indexing strategies, query execution plans, and transaction isolation in MySQL.",
                        "4 Weeks",
                        "Meera Deshmukh",
                        new BigDecimal("3499.00")
                ),
                new Course(
                        "Applied Python for Data Analytics",
                        "Data Science",
                        "Analyze real-world datasets using Python, Pandas, NumPy, and data visualization workflows for business insights.",
                        "6 Weeks",
                        "Siddharth Verma",
                        new BigDecimal("3999.00")
                )
        );

        courseRepository.saveAll(sampleCourses);
        log.info("Seeded {} sample SkillConnect training courses", sampleCourses.size());
    }
}
