package com.skillconnect.enrollment.controller;

import com.skillconnect.enrollment.dto.EnrollmentCheckResponse;
import com.skillconnect.enrollment.dto.EnrollmentRequest;
import com.skillconnect.enrollment.dto.EnrollmentResponse;
import com.skillconnect.enrollment.security.AuthenticatedUser;
import com.skillconnect.enrollment.service.EnrollmentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping
    public ResponseEntity<EnrollmentResponse> enrollStudent(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody EnrollmentRequest request
    ) {
        if (request.studentId() != null && !request.studentId().equals(currentUser.userId())) {
            throw new AccessDeniedException("Students can only enroll themselves");
        }

        EnrollmentResponse response = enrollmentService.enrollStudent(currentUser.userId(), request.courseId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<EnrollmentResponse>> getEnrollmentsByStudent(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long studentId
    ) {
        if (!currentUser.isAdmin() && !studentId.equals(currentUser.userId())) {
            throw new AccessDeniedException("Students can only view their own enrollments");
        }

        return ResponseEntity.ok(enrollmentService.getEnrollmentsByStudent(studentId));
    }

    @GetMapping("/check")
    public ResponseEntity<EnrollmentCheckResponse> checkEnrollment(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam Long studentId,
            @RequestParam Long courseId
    ) {
        if (!currentUser.isAdmin() && !studentId.equals(currentUser.userId())) {
            throw new AccessDeniedException("Students can only check their own enrollments");
        }

        return ResponseEntity.ok(enrollmentService.checkEnrollment(studentId, courseId));
    }
}
