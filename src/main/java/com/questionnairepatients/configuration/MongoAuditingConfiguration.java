package com.questionnairepatients.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

/**
 * Active le renseignement automatique des dates de création et de mise à jour des documents MongoDB.
 */
@Configuration
@EnableMongoAuditing
public class MongoAuditingConfiguration {

}