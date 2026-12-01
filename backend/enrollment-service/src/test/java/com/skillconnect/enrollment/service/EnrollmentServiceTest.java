package com.skillconnect.enrollment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.skillconnect.enrollment.client.CourseClient;
import com.skillconnect.enrollment.dto.CourseSummaryDto;
import com.skillconnect.enrollment.dto.EnrollmentCheckResponse;
import com.skillconnect.enrollment.dto.EnrollmentResponse;
import com.skillconnect.enrollment.entity.Enrollment;
import com.skillconnect.enrollment.entity.EnrollmentStatus;
import com.skillconnect.enrollment.exception.CourseNotFoundException;
import com.skillconnect.enrollment.exception.CourseServiceUnavailableException;
import com.skillconnect.enrollment.exception.DuplicateEnrollmentException;
import com.skillconnect.enrollment.repository.EnrollmentRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private CourseClient courseClient;

    @InjectMocks
    private EnrollmentService enrollmentService;

    @Test
    void enrollStudent_shouldCheckDuplicateValidateCourseSaveAndReturnEnrichedResponse() {
        Long studentId = 10L;
        Long courseId = 20L;
        CourseSummaryDto course = buildCourseSummary(courseId, "Spring Boot Microservices");

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId)).thenReturn(false);
        when(courseClient.getCourseById(courseId)).thenReturn(course);
        when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(invocation -> {
            Enrollment saved = invocation.getArgument(0);
            saved.setId(100L);
            saved.setEnrollmentDate(LocalDateTime.now());
            return saved;
        });

        EnrollmentResponse response = enrollmentService.enrollStudent(studentId, courseId);

        InOrder order = inOrder(enrollmentRepository, courseClient);
        order.verify(enrollmentRepository).existsByStudentIdAndCourseId(studentId, courseId);
        order.verify(courseClient).getCourseById(courseId);
        order.verify(enrollmentRepository).save(any(Enrollment.class));

        ArgumentCaptor<Enrollment> captor = ArgumentCaptor.forClass(Enrollment.class);
        verify(enrollmentRepository).save(captor.capture());
        Enrollment persisted = captor.getValue();
        assertThat(persisted.getStudentId()).isEqualTo(studentId);
        assertThat(persisted.getCourseId()).isEqualTo(courseId);
        assertThat(persisted.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.studentId()).isEqualTo(studentId);
        assertThat(response.courseId()).isEqualTo(courseId);
        assertThat(response.status()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(response.course()).isEqualTo(course);
    }

    @Test
    void enrollStudent_shouldThrowDuplicateEnrollmentException_andNeverCallCourseClientOrSave() {
        Long studentId = 10L;
        Long courseId = 20L;
        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId)).thenReturn(true);

        assertThatThrownBy(() -> enrollmentService.enrollStudent(studentId, courseId))
                .isInstanceOf(DuplicateEnrollmentException.class)
                .hasMessageContaining("10")
                .hasMessageContaining("20");

        verify(courseClient, never()).getCourseById(any());
        verify(enrollmentRepository, never()).save(any(Enrollment.class));
    }

    @Test
    void enrollStudent_shouldThrowCourseNotFoundException_andNeverSave() {
        Long studentId = 10L;
        Long courseId = 999L;
        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId)).thenReturn(false);
        when(courseClient.getCourseById(courseId)).thenThrow(new CourseNotFoundException(courseId));

        assertThatThrownBy(() -> enrollmentService.enrollStudent(studentId, courseId))
                .isInstanceOf(CourseNotFoundException.class)
                .hasMessageContaining("999");

        verify(enrollmentRepository, never()).save(any(Enrollment.class));
    }

    @Test
    void enrollStudent_shouldThrowCourseServiceUnavailableException_andNeverSave() {
        Long studentId = 10L;
        Long courseId = 20L;
        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId)).thenReturn(false);
        when(courseClient.getCourseById(courseId))
                .thenThrow(new CourseServiceUnavailableException("Course service is unreachable"));

        assertThatThrownBy(() -> enrollmentService.enrollStudent(studentId, courseId))
                .isInstanceOf(CourseServiceUnavailableException.class)
                .hasMessageContaining("unreachable");

        verify(enrollmentRepository, never()).save(any(Enrollment.class));
    }

    @Test
    void getEnrollmentsByStudent_shouldReturnEnrichedListAndHandleMissingOrUnavailableCourseGracefully() {
        Long studentId = 10L;
        Enrollment recent = buildEnrollment(2L, studentId, 20L);
        Enrollment olderWithMissingCourse = buildEnrollment(1L, studentId, 30L);
        CourseSummaryDto course20 = buildCourseSummary(20L, "Spring Boot Microservices");

        when(enrollmentRepository.findByStudentIdOrderByEnrollmentDateDesc(studentId))
                .thenReturn(List.of(recent, olderWithMissingCourse));
        when(courseClient.getCourseByIdSafe(20L)).thenReturn(Optional.of(course20));
        when(courseClient.getCourseByIdSafe(30L)).thenReturn(Optional.empty());

        List<EnrollmentResponse> responses = enrollmentService.getEnrollmentsByStudent(studentId);

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).id()).isEqualTo(2L);
        assertThat(responses.get(0).course()).isEqualTo(course20);
        assertThat(responses.get(1).id()).isEqualTo(1L);
        assertThat(responses.get(1).courseId()).isEqualTo(30L);
        assertThat(responses.get(1).course()).isNull();
    }

    @Test
    void checkEnrollment_shouldReturnTrueWhenEnrolledAndFalseWhenNotEnrolled() {
        when(enrollmentRepository.existsByStudentIdAndCourseId(10L, 20L)).thenReturn(true);
        when(enrollmentRepository.existsByStudentIdAndCourseId(10L, 21L)).thenReturn(false);

        EnrollmentCheckResponse enrolledCheck = enrollmentService.checkEnrollment(10L, 20L);
        EnrollmentCheckResponse notEnrolledCheck = enrollmentService.checkEnrollment(10L, 21L);

        assertThat(enrolledCheck).isEqualTo(new EnrollmentCheckResponse(10L, 20L, true));
        assertThat(notEnrolledCheck).isEqualTo(new EnrollmentCheckResponse(10L, 21L, false));
    }

    private Enrollment buildEnrollment(Long id, Long studentId, Long courseId) {
        Enrollment enrollment = new Enrollment(studentId, courseId, EnrollmentStatus.ENROLLED);
        enrollment.setId(id);
        enrollment.setEnrollmentDate(LocalDateTime.now());
        return enrollment;
    }

    private CourseSummaryDto buildCourseSummary(Long courseId, String title) {
        return new CourseSummaryDto(
                courseId,
                title,
                "Backend Development",
                "8 Weeks",
                "Ananya Iyer",
                new BigDecimal("4999.00")
        );
    }
}
