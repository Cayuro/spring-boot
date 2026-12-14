package com.epam.gymcrm.controllers;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

/**
 * Los tests de controller "standalone" no levantan Spring Boot, así que no reciben el ObjectMapper
 * configurado por application.yml. Este helper reproduce esa misma configuración (spring.jackson.*).
 */
final class TestJson {

    private TestJson() {
    }

    static ObjectMapper mapper() {
        return Jackson2ObjectMapperBuilder.json()
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .featuresToEnable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
    }
}
