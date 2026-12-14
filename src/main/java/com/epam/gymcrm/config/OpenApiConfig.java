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

import java.util.Map;

/**
 * Metadatos globales de la documentación. Lo demás (rutas, parámetros, schemas de los DTO,
 * validaciones) lo deduce springdoc leyendo los controllers y los records en tiempo de ejecución.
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
                // Requisito global: todos los endpoints lo piden salvo los que declaren @SecurityRequirements vacío
                .addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH));
    }

    /**
     * Conecta el DTO ErrorResponse con la documentación: todas las respuestas 4xx/5xx declaradas con
     * @ApiResponse (que solo traen código y descripción) reciben automáticamente el schema ErrorResponse,
     * el mismo record que devuelve GlobalExceptionHandler. Documentación y comportamiento no se desincronizan.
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
                            if (response.getContent() == null || response.getContent().isEmpty()) {
                                response.setContent(new Content().addMediaType(
                                        "application/json", new MediaType().schema(errorRef)));
                            }
                        }
                    })));
        };
    }
}
