package com.skillconnect.course.repository;

import com.skillconnect.course.entity.Course;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseRepository extends JpaRepository<Course, Long> {

    List<Course> findAllByOrderByCreatedAtDesc();

    @Query("""
            SELECT c FROM Course c
            WHERE (:title IS NULL OR LOWER(c.title) LIKE LOWER(CONCAT('%', :title, '%')))
              AND (:category IS NULL OR LOWER(c.category) LIKE LOWER(CONCAT('%', :category, '%')))
            ORDER BY c.createdAt DESC
            """)
    List<Course> searchCourses(@Param("title") String title, @Param("category") String category);
}
