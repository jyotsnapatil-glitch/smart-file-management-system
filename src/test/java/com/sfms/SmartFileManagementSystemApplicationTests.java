package com.sfms;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SmartFileManagementSystemApplicationTests {

    @Test
    void contextLoads() {
        // Verifies the Spring application context starts up successfully
        // with an in-memory H2 database (see application-test.properties).
    }

}
