package com.skillconnect.enrollment.service;

import com.skillconnect.enrollment.client.CourseClient;
import com.skillconnect.enrollment.dto.CourseSummaryDto;
import com.skillconnect.enrollment.dto.EnrollmentCheckResponse;
import com.skillconnect.enrollment.dto.EnrollmentResponse;
import com.skillconnect.enrollment.entity.Enrollment;
import com.skillconnect.enrollment.entity.EnrollmentStatus;
import com.skillconnect.enrollment.exception.DuplicateEnrollmentException;
import com.skillconnect.enrollment.repository.EnrollmentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseClient courseClient;

    public EnrollmentService(EnrollmentRepository enrollmentRepository, CourseClient courseClient) {
        this.enrollmentRepository = enrollmentRepository;
        this.courseClient = courseClient;
    }

    @Transactional
    public EnrollmentResponse enrollStudent(Long studentId, Long courseId) {
        if (enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId)) {
            throw new DuplicateEnrollmentException(studentId, courseId);
        }

        CourseSummaryDto course = courseClient.getCourseById(courseId);
        Enrollment enrollment = new Enrollment(studentId, courseId, EnrollmentStatus.ENROLLED);
        Enrollment savedEnrollment = enrollmentRepository.save(enrollment);

        return EnrollmentResponse.from(savedEnrollment, course);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getEnrollmentsByStudent(Long studentId) {
        return enrollmentRepository.findByStudentIdOrderByEnrollmentDateDesc(studentId)
                .stream()
                .map(enrollment -> {
                    CourseSummaryDto course = courseClient.getCourseByIdSafe(enrollment.getCourseId()).orElse(null);
                    return EnrollmentResponse.from(enrollment, course);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public EnrollmentCheckResponse checkEnrollment(Long studentId, Long courseId) {
        boolean enrolled = enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId);
        return new EnrollmentCheckResponse(studentId, courseId, enrolled);
    }
}
