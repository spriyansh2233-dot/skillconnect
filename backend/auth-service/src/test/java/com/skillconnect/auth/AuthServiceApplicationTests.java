package com.skillconnect.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.skillconnect.auth.controller.HealthController;
import org.junit.jupiter.api.Test;

class AuthServiceApplicationTests {

    @Test
    void healthEndpointReturnsUpStatus() {
        HealthController controller = new HealthController();
        assertThat(controller.health())
                .containsEntry("service", "auth-service")
                .containsEntry("status", "UP");
    }
}
