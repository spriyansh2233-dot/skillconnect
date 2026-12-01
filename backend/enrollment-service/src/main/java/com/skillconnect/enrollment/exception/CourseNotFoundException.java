package com.skillconnect.enrollment.exception;

public class CourseNotFoundException extends RuntimeException {

    public CourseNotFoundException(Long courseId) {
        super("Course not found with id: " + courseId);
    }

    public CourseNotFoundException(String message) {
        super(message);
    }
}
