package com.questionnairepatients.repository;

import com.questionnairepatients.model.entity.Patient;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Implémentation des requêtes personnalisées sur les patients.
 * Permet de combiner plusieurs filtres : seuls les patients correspondant à tous les filtres renseignés sont renvoyés.
 */
public class PatientRepositoryCustomImpl implements PatientRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    public PatientRepositoryCustomImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public Page<@NonNull Patient> search(String establishmentId, String service, String name, Pageable pageable) {
        Query query = new Query();

        // établissement : correspondance exacte sur l'identifiant
        if (StringUtils.hasText(establishmentId)) {
            query.addCriteria(Criteria.where("establishmentId").is(establishmentId));
        }

        // service : correspondance exacte
        if (StringUtils.hasText(service)) {
            query.addCriteria(Criteria.where("service").is(service));
        }

        // nom : recherche « contient », insensible à la casse, sur le nom ou le prénom ;
        // le texte est échappé pour ne jamais être interprété comme une expression régulière
        if (StringUtils.hasText(name)) {
            String text = Pattern.quote(name.trim());

            query.addCriteria(new Criteria().orOperator(
                    Criteria.where("lastName").regex(text, "i"),
                    Criteria.where("firstName").regex(text, "i")
            ));
        }

        // le total est compté avant l'ajout des limites de pagination à la requête
        long total = mongoTemplate.count(query, Patient.class);
        List<Patient> patients = mongoTemplate.find(query.with(pageable), Patient.class);

        return new PageImpl<>(patients, pageable, total);
    }

}