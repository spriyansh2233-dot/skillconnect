package com.skillconnect.enrollment.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.skillconnect.enrollment.dto.CourseSummaryDto;
import com.skillconnect.enrollment.dto.EnrollmentCheckResponse;
import com.skillconnect.enrollment.dto.EnrollmentResponse;
import com.skillconnect.enrollment.entity.EnrollmentStatus;
import com.skillconnect.enrollment.exception.CourseNotFoundException;
import com.skillconnect.enrollment.exception.CourseServiceUnavailableException;
import com.skillconnect.enrollment.exception.DuplicateEnrollmentException;
import com.skillconnect.enrollment.exception.EnrollmentExceptionHandler;
import com.skillconnect.enrollment.security.JwtAuthenticationFilter;
import com.skillconnect.enrollment.security.JwtTokenValidator;
import com.skillconnect.enrollment.security.SecurityConfig;
import com.skillconnect.enrollment.service.EnrollmentService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EnrollmentController.class)
@Import({
        SecurityConfig.class,
        JwtTokenValidator.class,
        JwtAuthenticationFilter.class,
        EnrollmentExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=" + EnrollmentControllerTest.TEST_SECRET,
        "app.cors.allowed-origins=http://localhost:5173"
})
class EnrollmentControllerTest {

    static final String TEST_SECRET =
            "c2tpbGxjb25uZWN0LXNlY3JldC1rZXktZm9yLWxvY2FsLWRldi1vbmx5LTI1Ni1iaXRzLXNlY3VyZQ==";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EnrollmentService enrollmentService;

    @Test
    void enrollStudent_shouldReturn401WithNoToken() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":5}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/enrollments"));

        verify(enrollmentService, never()).enrollStudent(any(), any());
    }

    @Test
    void enrollStudent_shouldReturn403WithAdminToken() throws Exception {
        String adminToken = generateJwt("admin@skillconnect.com", 1L, "ADMIN");

        mockMvc.perform(post("/api/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":5}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.path").value("/api/enrollments"));

        verify(enrollmentService, never()).enrollStudent(any(), any());
    }

    @Test
    void enrollStudent_shouldReturn403WhenStudentSpoofsAnotherStudentId() throws Exception {
        String student10Token = generateJwt("student10@skillconnect.com", 10L, "STUDENT");

        mockMvc.perform(post("/api/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + student10Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":20,\"courseId\":5}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Students can only enroll themselves"));

        verify(enrollmentService, never()).enrollStudent(any(), any());
    }

    @Test
    void enrollStudent_shouldReturn201WhenStudentEnrollsSelfWithoutStudentIdInBody() throws Exception {
        String student10Token = generateJwt("student10@skillconnect.com", 10L, "STUDENT");
        EnrollmentResponse response = buildEnrollmentResponse(100L, 10L, 5L);

        when(enrollmentService.enrollStudent(10L, 5L)).thenReturn(response);

        mockMvc.perform(post("/api/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + student10Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100L))
                .andExpect(jsonPath("$.studentId").value(10L))
                .andExpect(jsonPath("$.courseId").value(5L))
                .andExpect(jsonPath("$.status").value("ENROLLED"))
                .andExpect(jsonPath("$.course.title").value("Spring Boot Microservices"));

        verify(enrollmentService).enrollStudent(10L, 5L);
    }

    @Test
    void enrollStudent_shouldReturn409WhenDuplicateEnrollmentOccurs() throws Exception {
        String student10Token = generateJwt("student10@skillconnect.com", 10L, "STUDENT");
        when(enrollmentService.enrollStudent(10L, 5L))
                .thenThrow(new DuplicateEnrollmentException(10L, 5L));

        mockMvc.perform(post("/api/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + student10Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":5}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/enrollments"));
    }

    @Test
    void enrollStudent_shouldReturn404WhenCourseNotFound() throws Exception {
        String student10Token = generateJwt("student10@skillconnect.com", 10L, "STUDENT");
        when(enrollmentService.enrollStudent(10L, 999L))
                .thenThrow(new CourseNotFoundException(999L));

        mockMvc.perform(post("/api/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + student10Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":999}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Course not found with id: 999"));
    }

    @Test
    void enrollStudent_shouldReturn503WhenCourseServiceUnavailable() throws Exception {
        String student10Token = generateJwt("student10@skillconnect.com", 10L, "STUDENT");
        when(enrollmentService.enrollStudent(10L, 5L))
                .thenThrow(new CourseServiceUnavailableException("Course service is unreachable"));

        mockMvc.perform(post("/api/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + student10Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":5}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("Course service is unreachable"));
    }

    @Test
    void getEnrollmentsByStudent_shouldReturn200ForOwnerStudent() throws Exception {
        String student10Token = generateJwt("student10@skillconnect.com", 10L, "STUDENT");
        when(enrollmentService.getEnrollmentsByStudent(10L))
                .thenReturn(List.of(buildEnrollmentResponse(100L, 10L, 5L)));

        mockMvc.perform(get("/api/enrollments/student/10")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + student10Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(10L))
                .andExpect(jsonPath("$[0].courseId").value(5L));
    }

    @Test
    void getEnrollmentsByStudent_shouldReturn200ForAdmin() throws Exception {
        String adminToken = generateJwt("admin@skillconnect.com", 1L, "ADMIN");
        when(enrollmentService.getEnrollmentsByStudent(10L))
                .thenReturn(List.of(buildEnrollmentResponse(100L, 10L, 5L)));

        mockMvc.perform(get("/api/enrollments/student/10")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(10L));
    }

    @Test
    void getEnrollmentsByStudent_shouldReturn403ForDifferentStudent() throws Exception {
        String student20Token = generateJwt("student20@skillconnect.com", 20L, "STUDENT");

        mockMvc.perform(get("/api/enrollments/student/10")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + student20Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Students can only view their own enrollments"));

        verify(enrollmentService, never()).getEnrollmentsByStudent(any());
    }

    @Test
    void checkEnrollment_shouldReturn200ForOwnerStudent() throws Exception {
        String student10Token = generateJwt("student10@skillconnect.com", 10L, "STUDENT");
        when(enrollmentService.checkEnrollment(10L, 5L))
                .thenReturn(new EnrollmentCheckResponse(10L, 5L, true));

        mockMvc.perform(get("/api/enrollments/check")
                        .param("studentId", "10")
                        .param("courseId", "5")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + student10Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(10L))
                .andExpect(jsonPath("$.courseId").value(5L))
                .andExpect(jsonPath("$.enrolled").value(true));
    }

    @Test
    void checkEnrollment_shouldReturn403ForDifferentStudent() throws Exception {
        String student20Token = generateJwt("student20@skillconnect.com", 20L, "STUDENT");

        mockMvc.perform(get("/api/enrollments/check")
                        .param("studentId", "10")
                        .param("courseId", "5")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + student20Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Students can only check their own enrollments"));

        verify(enrollmentService, never()).checkEnrollment(any(), any());
    }

    private String generateJwt(String email, Long userId, String role) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_SECRET));
        Date now = new Date();
        Date expiry = new Date(now.getTime() + 3600000L);

        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    private EnrollmentResponse buildEnrollmentResponse(Long id, Long studentId, Long courseId) {
        CourseSummaryDto course = new CourseSummaryDto(
                courseId,
                "Spring Boot Microservices",
                "Backend Development",
                "8 Weeks",
                "Ananya Iyer",
                new BigDecimal("4999.00")
        );
        return new EnrollmentResponse(
                id,
                studentId,
                courseId,
                LocalDateTime.now(),
                EnrollmentStatus.ENROLLED,
                course
        );
    }
}
