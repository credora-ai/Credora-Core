package io.credora.core.config;

import java.time.Clock;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(title = "Credora Core API", version = "v1",
        description = "Read-only financial investigation tools for Credora's educational simulation. Money uses a single simulated currency and business dates use UTC. See docs/api-examples.md for seeded requests and responses."))
public class CoreConfiguration {

    @Bean
    Clock businessClock() {
        return Clock.systemUTC();
    }
}
