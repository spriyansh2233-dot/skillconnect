package com.skillconnect.course.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.skillconnect.course.dto.CourseRequest;
import com.skillconnect.course.dto.CourseResponse;
import com.skillconnect.course.entity.Course;
import com.skillconnect.course.exception.CourseNotFoundException;
import com.skillconnect.course.repository.CourseRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private CourseService courseService;

    @Test
    void getAllCourses_shouldReturnCoursesOrderedByCreatedAtDesc() {
        Course first = buildCourse(2L, "React & TypeScript", "Frontend", new BigDecimal("4499.00"));
        Course second = buildCourse(1L, "Spring Boot APIs", "Backend", new BigDecimal("4999.00"));

        when(courseRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(first, second));

        List<CourseResponse> responses = courseService.getAllCourses();

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).id()).isEqualTo(2L);
        assertThat(responses.get(0).title()).isEqualTo("React & TypeScript");
        assertThat(responses.get(1).id()).isEqualTo(1L);
        verify(courseRepository).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void getCourseById_shouldReturnCourseResponse_whenCourseExists() {
        Course course = buildCourse(10L, "Spring Boot APIs", "Backend", new BigDecimal("4999.00"));
        when(courseRepository.findById(10L)).thenReturn(Optional.of(course));

        CourseResponse response = courseService.getCourseById(10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("Spring Boot APIs");
        assertThat(response.category()).isEqualTo("Backend");
        assertThat(response.fee()).isEqualByComparingTo("4999.00");
    }

    @Test
    void getCourseById_shouldThrowCourseNotFoundException_whenCourseDoesNotExist() {
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseService.getCourseById(99L))
                .isInstanceOf(CourseNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void searchCourses_shouldTrimNonBlankParamsAndReturnMatches() {
        Course course = buildCourse(5L, "Spring Boot Mastery", "Backend Development", new BigDecimal("4999.00"));
        when(courseRepository.searchCourses("spring", "backend")).thenReturn(List.of(course));

        List<CourseResponse> responses = courseService.searchCourses("  spring  ", " backend ");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).id()).isEqualTo(5L);
        verify(courseRepository).searchCourses("spring", "backend");
    }

    @Test
    void searchCourses_shouldNormalizeBlankParamsToNull() {
        Course course = buildCourse(1L, "Docker Basics", "DevOps", new BigDecimal("2999.00"));
        when(courseRepository.searchCourses(null, null)).thenReturn(List.of(course));

        List<CourseResponse> responses = courseService.searchCourses("   ", "");

        assertThat(responses).hasSize(1);
        verify(courseRepository).searchCourses(null, null);
    }

    @Test
    void searchCourses_shouldKeepValidFilterWhenOtherParamIsBlankOrNull() {
        Course course = buildCourse(3L, "Kubernetes Deep Dive", "DevOps", new BigDecimal("5499.00"));
        when(courseRepository.searchCourses(null, "DevOps")).thenReturn(List.of(course));

        List<CourseResponse> responses = courseService.searchCourses("   ", " DevOps ");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).category()).isEqualTo("DevOps");
        verify(courseRepository).searchCourses(null, "DevOps");
    }

    @Test
    void createCourse_shouldPersistTrimmedCourseAndReturnResponse() {
        CourseRequest request = new CourseRequest(
                "  Spring Boot Microservices  ",
                "  Backend Development  ",
                "  Hands-on microservices course with Java 21 and Spring Boot.  ",
                "  8 Weeks  ",
                "  Ananya Iyer  ",
                new BigDecimal("4999.00")
        );

        when(courseRepository.save(any(Course.class))).thenAnswer(invocation -> {
            Course saved = invocation.getArgument(0);
            saved.setId(15L);
            LocalDateTime now = LocalDateTime.now();
            saved.setCreatedAt(now);
            saved.setUpdatedAt(now);
            return saved;
        });

        CourseResponse response = courseService.createCourse(request);

        ArgumentCaptor<Course> captor = ArgumentCaptor.forClass(Course.class);
        verify(courseRepository).save(captor.capture());

        Course persisted = captor.getValue();
        assertThat(persisted.getTitle()).isEqualTo("Spring Boot Microservices");
        assertThat(persisted.getCategory()).isEqualTo("Backend Development");
        assertThat(persisted.getDescription()).isEqualTo("Hands-on microservices course with Java 21 and Spring Boot.");
        assertThat(persisted.getDuration()).isEqualTo("8 Weeks");
        assertThat(persisted.getTrainer()).isEqualTo("Ananya Iyer");
        assertThat(persisted.getFee()).isEqualByComparingTo("4999.00");

        assertThat(response.id()).isEqualTo(15L);
        assertThat(response.title()).isEqualTo("Spring Boot Microservices");
    }

    @Test
    void updateCourse_shouldUpdateFieldsAndReturnResponse_whenCourseExists() {
        Course existing = buildCourse(7L, "Old Title", "Old Category", new BigDecimal("1999.00"));
        CourseRequest request = new CourseRequest(
                "  Updated Title  ",
                "  Cloud Native  ",
                "  Updated detailed course description for cloud native systems.  ",
                "  10 Weeks  ",
                "  Vikram Nair  ",
                new BigDecimal("5999.00")
        );

        when(courseRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(courseRepository.save(existing)).thenReturn(existing);

        CourseResponse response = courseService.updateCourse(7L, request);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.title()).isEqualTo("Updated Title");
        assertThat(response.category()).isEqualTo("Cloud Native");
        assertThat(response.description()).isEqualTo("Updated detailed course description for cloud native systems.");
        assertThat(response.duration()).isEqualTo("10 Weeks");
        assertThat(response.trainer()).isEqualTo("Vikram Nair");
        assertThat(response.fee()).isEqualByComparingTo("5999.00");
        verify(courseRepository).save(existing);
    }

    @Test
    void updateCourse_shouldThrowCourseNotFoundException_whenCourseDoesNotExist() {
        CourseRequest request = new CourseRequest(
                "Updated Title",
                "Cloud Native",
                "Updated detailed course description for cloud native systems.",
                "10 Weeks",
                "Vikram Nair",
                new BigDecimal("5999.00")
        );

        when(courseRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseService.updateCourse(404L, request))
                .isInstanceOf(CourseNotFoundException.class)
                .hasMessageContaining("404");

        verify(courseRepository, never()).save(any(Course.class));
    }

    @Test
    void deleteCourse_shouldDeleteCourse_whenCourseExists() {
        Course existing = buildCourse(8L, "SQL Tuning", "Database", new BigDecimal("3499.00"));
        when(courseRepository.findById(8L)).thenReturn(Optional.of(existing));

        courseService.deleteCourse(8L);

        verify(courseRepository).delete(existing);
    }

    @Test
    void deleteCourse_shouldThrowCourseNotFoundException_whenCourseDoesNotExist() {
        when(courseRepository.findById(88L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseService.deleteCourse(88L))
                .isInstanceOf(CourseNotFoundException.class)
                .hasMessageContaining("88");

        verify(courseRepository, never()).delete(any(Course.class));
    }

    private Course buildCourse(Long id, String title, String category, BigDecimal fee) {
        Course course = new Course(
                title,
                category,
                "Comprehensive hands-on SkillConnect training program.",
                "6 Weeks",
                "Ananya Iyer",
                fee
        );
        course.setId(id);
        LocalDateTime now = LocalDateTime.now();
        course.setCreatedAt(now);
        course.setUpdatedAt(now);
        return course;
    }
}
