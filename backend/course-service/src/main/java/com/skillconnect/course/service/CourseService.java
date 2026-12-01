package com.skillconnect.course.service;

import com.skillconnect.course.dto.CourseRequest;
import com.skillconnect.course.dto.CourseResponse;
import com.skillconnect.course.entity.Course;
import com.skillconnect.course.exception.CourseNotFoundException;
import com.skillconnect.course.repository.CourseRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseService {

    private final CourseRepository courseRepository;

    public CourseService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> getAllCourses() {
        return courseRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(CourseResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CourseResponse getCourseById(Long id) {
        Course course = findCourseById(id);
        return CourseResponse.from(course);
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> searchCourses(String title, String category) {
        String normalizedTitle = normalizeFilter(title);
        String normalizedCategory = normalizeFilter(category);

        return courseRepository.searchCourses(normalizedTitle, normalizedCategory)
                .stream()
                .map(CourseResponse::from)
                .toList();
    }

    @Transactional
    public CourseResponse createCourse(CourseRequest request) {
        Course course = new Course(
                request.title().trim(),
                request.category().trim(),
                request.description().trim(),
                request.duration().trim(),
                request.trainer().trim(),
                request.fee()
        );
        Course savedCourse = courseRepository.save(course);
        return CourseResponse.from(savedCourse);
    }

    @Transactional
    public CourseResponse updateCourse(Long id, CourseRequest request) {
        Course course = findCourseById(id);
        course.setTitle(request.title().trim());
        course.setCategory(request.category().trim());
        course.setDescription(request.description().trim());
        course.setDuration(request.duration().trim());
        course.setTrainer(request.trainer().trim());
        course.setFee(request.fee());

        Course updatedCourse = courseRepository.save(course);
        return CourseResponse.from(updatedCourse);
    }

    @Transactional
    public void deleteCourse(Long id) {
        Course course = findCourseById(id);
        courseRepository.delete(course);
    }

    private Course findCourseById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException(id));
    }

    private String normalizeFilter(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
