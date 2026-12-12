package io.credora.core.config;

import java.io.IOException;
import java.util.Map;

import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Configuration
class ApiExampleConfiguration {

    @Bean
    OpenApiCustomizer seededExamples(JsonMapper mapper) throws IOException {
        var resource = new ClassPathResource("openapi/seed-examples.json");
        Map<String, SeedExample> examples;
        try (var stream = resource.getInputStream()) {
            examples = mapper.readValue(stream, new TypeReference<>() {});
        }

        return api -> {
            api.getComponents().addSecuritySchemes("bearerAuth", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"));
            var problem = api.getComponents().getSchemas().get("ProblemDetail");
            problem.getProperties().remove("properties");
            problem.addProperty("code", new StringSchema()
                    .description("Machine-readable error code")
                    .example("RESOURCE_NOT_FOUND"));

            api.getPaths().values().forEach(path -> {
                var operation = path.getGet();
                if (operation == null) {
                    return;
                }
                operation.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
                var example = examples.get(operation.getOperationId());
                if (example != null) {
                    operation.setDescription(operation.getDescription() + "\n\nExample request `GET "
                            + example.request() + "`.");
                    var content = operation.getResponses().get("200").getContent();
                    var json = content.remove(MediaType.ALL_VALUE);
                    if (json == null) {
                        json = content.get(MediaType.APPLICATION_JSON_VALUE);
                    }
                    json.setExample(example.response());
                    content.addMediaType(MediaType.APPLICATION_JSON_VALUE, json);
                }
            });
        };
    }

    private record SeedExample(String request, Map<String, Object> response) {
    }
}
