package com.skillconnect.enrollment.dto;

public record EnrollmentCheckResponse(
        Long studentId,
        Long courseId,
        boolean enrolled
) {
}
