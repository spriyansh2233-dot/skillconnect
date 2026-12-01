package com.skillconnect.enrollment.dto;

import com.skillconnect.enrollment.entity.Enrollment;
import com.skillconnect.enrollment.entity.EnrollmentStatus;
import java.time.LocalDateTime;

public record EnrollmentResponse(
        Long id,
        Long studentId,
        Long courseId,
        LocalDateTime enrollmentDate,
        EnrollmentStatus status,
        CourseSummaryDto course
) {
    public static EnrollmentResponse from(Enrollment enrollment, CourseSummaryDto course) {
        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getStudentId(),
                enrollment.getCourseId(),
                enrollment.getEnrollmentDate(),
                enrollment.getStatus(),
                course
        );
    }
}
