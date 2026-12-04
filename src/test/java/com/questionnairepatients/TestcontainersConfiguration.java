package com.questionnairepatients;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Configuration de test qui démarre MongoDB dans un conteneur Docker.
 * Avec @ServiceConnection, Spring Boot connecte automatiquement l'application à ce conteneur,
 * sans configuration d'URI manuelle.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    MongoDBContainer mongoDbContainer() {
        return new MongoDBContainer(DockerImageName.parse("mongo:8"));
    }

    // valeurs pour les variables de application.properties, afin que les tests
    // fonctionnent sans fichier .env - l'URI réelle est fournie par @ServiceConnection
    @Bean
    DynamicPropertyRegistrar mongoPlaceholders() {
        return registry -> {
            registry.add("MONGO_INITDB_ROOT_USERNAME", () -> "test");
            registry.add("MONGO_INITDB_ROOT_PASSWORD", () -> "test");
            registry.add("MONGO_INITDB_DATABASE", () -> "test");
        };
    }

}