package com.skillconnect.course.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillconnect.course.dto.CourseRequest;
import com.skillconnect.course.dto.CourseResponse;
import com.skillconnect.course.exception.CourseExceptionHandler;
import com.skillconnect.course.exception.CourseNotFoundException;
import com.skillconnect.course.security.JwtAuthenticationFilter;
import com.skillconnect.course.security.JwtTokenValidator;
import com.skillconnect.course.security.SecurityConfig;
import com.skillconnect.course.service.CourseService;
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

@WebMvcTest(CourseController.class)
@Import({
        SecurityConfig.class,
        JwtTokenValidator.class,
        JwtAuthenticationFilter.class,
        CourseExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=" + CourseControllerTest.TEST_SECRET,
        "app.cors.allowed-origins=http://localhost:5173"
})
class CourseControllerTest {

    static final String TEST_SECRET =
            "c2tpbGxjb25uZWN0LXNlY3JldC1rZXktZm9yLWxvY2FsLWRldi1vbmx5LTI1Ni1iaXRzLXNlY3VyZQ==";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CourseService courseService;

    @Test
    void getAllCourses_shouldReturn200WithoutAuth() throws Exception {
        CourseResponse course = buildResponse(1L, "Spring Boot Microservices", "Backend Development");
        when(courseService.getAllCourses()).thenReturn(List.of(course));

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].title").value("Spring Boot Microservices"));
    }

    @Test
    void getCourseById_shouldReturn404WhenNotFound() throws Exception {
        when(courseService.getCourseById(999L)).thenThrow(new CourseNotFoundException(999L));

        mockMvc.perform(get("/api/courses/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Course not found with id: 999"))
                .andExpect(jsonPath("$.path").value("/api/courses/999"));
    }

    @Test
    void createCourse_shouldReturn401WithNoToken() throws Exception {
        CourseRequest request = buildValidRequest();

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/courses"));

        verify(courseService, never()).createCourse(any(CourseRequest.class));
    }

    @Test
    void createCourse_shouldReturn401WithInvalidToken() throws Exception {
        CourseRequest request = buildValidRequest();

        mockMvc.perform(post("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verify(courseService, never()).createCourse(any(CourseRequest.class));
    }

    @Test
    void createCourse_shouldReturn403WithStudentJwt() throws Exception {
        CourseRequest request = buildValidRequest();
        String studentToken = generateJwt("student@skillconnect.com", 2L, "STUDENT");

        mockMvc.perform(post("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.path").value("/api/courses"));

        verify(courseService, never()).createCourse(any(CourseRequest.class));
    }

    @Test
    void createCourse_shouldReturn201WithAdminJwtAndValidBody() throws Exception {
        CourseRequest request = buildValidRequest();
        CourseResponse response = buildResponse(10L, request.title(), request.category());
        String adminToken = generateJwt("admin@skillconnect.com", 1L, "ADMIN");

        when(courseService.createCourse(any(CourseRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.title").value("Spring Boot Microservices"));

        verify(courseService).createCourse(any(CourseRequest.class));
    }

    @Test
    void createCourse_shouldReturn400WithAdminJwtAndInvalidBody() throws Exception {
        CourseRequest invalidRequest = new CourseRequest(
                "   ",
                "Backend",
                "Detailed valid description for the course.",
                "6 Weeks",
                "Ananya Iyer",
                new BigDecimal("-10.00")
        );
        String adminToken = generateJwt("admin@skillconnect.com", 1L, "ADMIN");

        mockMvc.perform(post("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.title").exists())
                .andExpect(jsonPath("$.validationErrors.fee").exists());

        verify(courseService, never()).createCourse(any(CourseRequest.class));
    }

    @Test
    void deleteCourse_shouldReturn403WithStudentJwt() throws Exception {
        String studentToken = generateJwt("student@skillconnect.com", 2L, "STUDENT");

        mockMvc.perform(delete("/api/courses/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.path").value("/api/courses/1"));

        verify(courseService, never()).deleteCourse(1L);
    }

    @Test
    void deleteCourse_shouldReturn204WithAdminJwt() throws Exception {
        String adminToken = generateJwt("admin@skillconnect.com", 1L, "ADMIN");
        doNothing().when(courseService).deleteCourse(1L);

        mockMvc.perform(delete("/api/courses/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        verify(courseService).deleteCourse(1L);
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

    private CourseRequest buildValidRequest() {
        return new CourseRequest(
                "Spring Boot Microservices",
                "Backend Development",
                "Build production-ready REST APIs with Java 21 and Spring Boot 3.",
                "8 Weeks",
                "Ananya Iyer",
                new BigDecimal("4999.00")
        );
    }

    private CourseResponse buildResponse(Long id, String title, String category) {
        LocalDateTime now = LocalDateTime.now();
        return new CourseResponse(
                id,
                title,
                category,
                "Build production-ready REST APIs with Java 21 and Spring Boot 3.",
                "8 Weeks",
                "Ananya Iyer",
                new BigDecimal("4999.00"),
                now,
                now
        );
    }
}
