package com.epam.gymcrm.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that springdoc generates the OpenAPI contract from CODE (controllers + DTOs), without a manual openapi.yaml.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    private JsonNode apiDocs() throws Exception {
        String json = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json);
    }

    @Test
    void documentsTheSeventeenRestEndpoints() throws Exception {
        JsonNode paths = apiDocs().get("paths");
        int operations = 0;
        Iterator<JsonNode> it = paths.elements();
        while (it.hasNext()) {
            operations += it.next().size();
        }
        assertEquals(17, operations);
    }

    @Test
    void dtoRecordsBecomeSchemasWithValidationAndDescriptions() throws Exception {
        JsonNode schema = apiDocs().at("/components/schemas/TraineeRegistrationRequest");
        assertTrue(schema.get("required").toString().contains("firstName"));
        assertEquals("Juanes", schema.at("/properties/firstName/example").asText());
        assertEquals("date", schema.at("/properties/dateOfBirth/format").asText());
    }

    @Test
    void errorResponsesPointToTheErrorResponseDto() throws Exception {
        JsonNode docs = apiDocs();
        assertTrue(docs.at("/components/schemas").has("ErrorResponse"));
        assertEquals("#/components/schemas/ErrorResponse",
                docs.at("/paths/~1api~1v1~1auth~1login/get/responses/401/content/application~1json/schema/$ref")
                        .asText());
        assertEquals("#/components/schemas/ErrorResponse",
                docs.at("/paths/~1api~1v1~1trainees~1{username}~1trainings/get/responses/400/content/application~1json/schema/$ref")
                        .asText());
        assertEquals(400,
                docs.at("/paths/~1api~1v1~1trainees~1{username}~1trainings/get/responses/400/content/application~1json/example/status")
                        .asInt());
        assertEquals("Bad Request",
                docs.at("/paths/~1api~1v1~1trainees~1{username}~1trainings/get/responses/400/content/application~1json/example/error")
                        .asText());
        assertEquals("#/components/schemas/ErrorResponse",
                docs.at("/paths/~1api~1v1~1trainees~1{username}~1trainings/get/responses/401/content/application~1json/schema/$ref")
                        .asText());
        assertEquals("#/components/schemas/ErrorResponse",
                docs.at("/paths/~1api~1v1~1trainees~1{username}~1trainings/get/responses/403/content/application~1json/schema/$ref")
                        .asText());
        assertEquals(403,
                docs.at("/paths/~1api~1v1~1trainees~1{username}~1trainings/get/responses/403/content/application~1json/example/status")
                        .asInt());
    }

    @Test
    void basicAuthIsGlobalExceptOnPublicEndpoints() throws Exception {
        JsonNode docs = apiDocs();
        assertEquals("basic", docs.at("/components/securitySchemes/basicAuth/scheme").asText());
        assertTrue(docs.at("/paths/~1api~1v1~1trainees/post/security").isArray());
        assertEquals(0, docs.at("/paths/~1api~1v1~1trainees/post/security").size());
        assertTrue(docs.at("/paths/~1api~1v1~1trainees~1{username}/get/security").isMissingNode());
    }

    @Test
    void swaggerUiIsServed() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
