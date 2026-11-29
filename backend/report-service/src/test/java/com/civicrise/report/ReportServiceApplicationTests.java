package com.civicrise.report;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        // Test-only values let a clean checkout run tests without production secrets.
        "app.jwt.secret=test-only-civicrise-secret-with-at-least-32-bytes",
        "app.jwt.issuer=civicrise-login-service",
        "spring.rabbitmq.username=test-user",
        "spring.rabbitmq.password=test-password"
})
class ReportServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
