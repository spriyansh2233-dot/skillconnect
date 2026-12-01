package com.skillconnect.enrollment.exception;

public class DuplicateEnrollmentException extends RuntimeException {

    public DuplicateEnrollmentException(Long studentId, Long courseId) {
        super("Student " + studentId + " is already enrolled in course " + courseId);
    }

    public DuplicateEnrollmentException(String message) {
        super(message);
    }
}
