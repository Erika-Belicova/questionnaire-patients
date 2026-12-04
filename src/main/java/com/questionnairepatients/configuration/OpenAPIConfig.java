package com.questionnairepatients.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration de la documentation OpenAPI.
 * Définit les métadonnées affichées dans Swagger UI.
 */
@Configuration
public class OpenAPIConfig {

    @Bean
    public OpenAPI defineOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Questionnaire patients")
                        .version("1.0.0")
                        .description("API REST de gestion des patients, des questionnaires et des participations."));
    }

}