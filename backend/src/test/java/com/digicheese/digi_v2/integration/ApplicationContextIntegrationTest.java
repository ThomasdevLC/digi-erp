package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

@IntegrationTest
class ApplicationContextIntegrationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void startsOnRealPostgresAndRedis() {
        assertThat(applicationContext).isNotNull();
    }
}
