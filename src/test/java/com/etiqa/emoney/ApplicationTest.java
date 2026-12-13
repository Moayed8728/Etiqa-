package com.etiqa.emoney;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class ApplicationTest {
    protected ConfigurableApplicationContext context;

    @BeforeAll
    void startApplication() {
        // Spring Framework 7's SpringExtension requires JUnit 6. Bootstrap directly for the course's JUnit 5 suite.
        var builder = new SpringApplicationBuilder(EtiqaEmoneyApplication.class).profiles("test");
        configure(builder);
        context = builder.run("--server.port=0");
        context.getAutowireCapableBeanFactory().autowireBean(this);
    }

    protected void configure(SpringApplicationBuilder builder) {
    }

    @AfterAll
    void stopApplication() {
        if (context != null) {
            context.close();
        }
    }
}
