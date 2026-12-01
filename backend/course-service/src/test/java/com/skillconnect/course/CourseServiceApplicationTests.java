package com.skillconnect.course;

import static org.assertj.core.api.Assertions.assertThat;

import com.skillconnect.course.controller.HealthController;
import org.junit.jupiter.api.Test;

class CourseServiceApplicationTests {

    @Test
    void healthEndpointReturnsUpStatus() {
        HealthController controller = new HealthController();
        assertThat(controller.health())
                .containsEntry("service", "course-service")
                .containsEntry("status", "UP");
    }
}
