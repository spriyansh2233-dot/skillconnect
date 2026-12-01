package com.skillconnect.enrollment.client;

import com.skillconnect.enrollment.dto.CourseSummaryDto;
import com.skillconnect.enrollment.exception.CourseNotFoundException;
import com.skillconnect.enrollment.exception.CourseServiceUnavailableException;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class CourseClient {

    private static final Logger log = LoggerFactory.getLogger(CourseClient.class);

    private final RestClient restClient;

    public CourseClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public CourseSummaryDto getCourseById(Long courseId) {
        try {
            CourseSummaryDto course = restClient.get()
                    .uri("/api/courses/{id}", courseId)
                    .retrieve()
                    .body(CourseSummaryDto.class);

            if (course == null) {
                throw new CourseServiceUnavailableException(
                        "Course service returned an empty response for course id: " + courseId
                );
            }
            return course;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new CourseNotFoundException(courseId);
        } catch (ResourceAccessException ex) {
            throw new CourseServiceUnavailableException("Course service is unreachable", ex);
        } catch (RestClientException ex) {
            throw new CourseServiceUnavailableException("Course service request failed", ex);
        }
    }

    public Optional<CourseSummaryDto> getCourseByIdSafe(Long courseId) {
        try {
            return Optional.of(getCourseById(courseId));
        } catch (CourseNotFoundException | CourseServiceUnavailableException ex) {
            log.warn("Unable to fetch course details for courseId={}: {}", courseId, ex.getMessage());
            return Optional.empty();
        }
    }
}
