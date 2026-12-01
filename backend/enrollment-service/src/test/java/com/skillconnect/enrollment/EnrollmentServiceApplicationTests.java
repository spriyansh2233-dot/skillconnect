package com.skillconnect.enrollment;

import static org.assertj.core.api.Assertions.assertThat;

import com.skillconnect.enrollment.controller.HealthController;
import org.junit.jupiter.api.Test;

class EnrollmentServiceApplicationTests {

    @Test
    void healthEndpointReturnsUpStatus() {
        HealthController controller = new HealthController();
        assertThat(controller.health())
                .containsEntry("service", "enrollment-service")
                .containsEntry("status", "UP");
    }
}
