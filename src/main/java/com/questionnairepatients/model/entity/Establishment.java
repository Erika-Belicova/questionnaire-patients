package com.questionnairepatients.model.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Entité représentant un établissement de santé.
 * Les patients sont rattachés à un établissement par référence.
 */
@Document(collection = "establishments")
@Getter
@Setter
public class Establishment {

    @Id
    private String id;

    private String name;

    private String city;

}