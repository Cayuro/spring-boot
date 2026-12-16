package com.epam.gymcrm.config;

import com.epam.gymcrm.dto.response.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global OpenAPI documentation metadata. Everything else (paths, parameters, DTO schemas,
 * validations) is inferred by springdoc at runtime from controllers and records.
 */
@Configuration
public class OpenApiConfig {

    public static final String BASIC_AUTH = "basicAuth";

    @Bean
    public OpenAPI gymCrmOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Gym CRM REST API")
                        .version("1.0.0")
                        .description("REST API built with Spring Boot, Spring MVC and Hibernate."))
                .components(new Components().addSecuritySchemes(BASIC_AUTH,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("basic")
                                .description("HTTP Basic: username and password of the trainee/trainer")))
                // Global requirement: all endpoints require Basic Auth unless annotated with empty @SecurityRequirements
                .addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH));
    }

    /**
     * Connects the ErrorResponse DTO to the OpenAPI spec: every 4xx/5xx @ApiResponse (declared with
     * only code and description) automatically receives the ErrorResponse schema, matching what
     * GlobalExceptionHandler returns so documentation and runtime behavior stay in sync.
     */
    @Bean
    @SuppressWarnings({"rawtypes", "unchecked"})
    public OpenApiCustomizer errorResponseCustomizer() {
        return openApi -> {
            Map<String, Schema> schemas = ModelConverters.getInstance().readAll(ErrorResponse.class);
            schemas.forEach((name, schema) -> openApi.getComponents().addSchemas(name, schema));
            Schema<?> errorRef = new Schema<>().$ref("#/components/schemas/ErrorResponse");
            openApi.getPaths().values().forEach(pathItem -> pathItem.readOperations().forEach(operation ->
                    operation.getResponses().forEach((code, response) -> {
                        if (code.startsWith("4") || code.startsWith("5")) {
                            MediaType mediaType = new MediaType()
                                    .schema(errorRef)
                                    .example(buildErrorExample(code, response.getDescription()));
                            response.setContent(new Content().addMediaType("application/json", mediaType));
                        }
                    })));
        };
    }

    private Map<String, Object> buildErrorExample(String code, String description) {
        int statusCode = Integer.parseInt(code);
        HttpStatus status = HttpStatus.resolve(statusCode);
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("timestamp", "2025-06-30T10:15:30Z");
        example.put("status", statusCode);
        example.put("error", status != null ? status.getReasonPhrase() : code);
        example.put("message", description != null ? description : "Error");
        example.put("transactionId", "3f2b8c1e-9a47-4d52-8e0b-7c1f4a9d2b6e");
        return example;
    }
}
