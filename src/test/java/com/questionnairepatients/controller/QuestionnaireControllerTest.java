package com.questionnairepatients.controller;

import com.questionnairepatients.TestcontainersConfiguration;
import com.questionnairepatients.model.entity.Question;
import com.questionnairepatients.model.entity.Questionnaire;
import com.questionnairepatients.model.enums.QuestionType;
import com.questionnairepatients.repository.QuestionnaireRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests d'intégration : contrôleur, service, repository et MongoDB réel (Testcontainers), via MockMvc
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class QuestionnaireControllerTest {

    private static final String QUESTIONNAIRES_URL = "/questionnaires";
    private static final String UNKNOWN_ID = "665f1a2b3c4d5e6f78901234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuestionnaireRepository questionnaireRepository;

    private Questionnaire questionnaire;

    @BeforeEach
    void setUp() {
        questionnaire = questionnaireRepository.save(createQuestionnaire());
    }

    @AfterEach
    void tearDown() {
        // les tests MongoDB ne sont pas annulés automatiquement, d'où le nettoyage explicite
        questionnaireRepository.deleteAll();
    }

    // un questionnaire existant est renvoyé avec ses questions et leurs règles
    @Test
    void getQuestionnaireByIdShouldReturnQuestionnaireWhenItExists() throws Exception {
        // act & assert
        mockMvc.perform(get(QUESTIONNAIRES_URL + "/" + questionnaire.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(questionnaire.getId()))
                .andExpect(jsonPath("$.title").value("Sortie d'hospitalisation"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.questions", hasSize(3)))

                // Q1 : note entière de 1 à 5, obligatoire
                .andExpect(jsonPath("$.questions[0].code").value("Q1"))
                .andExpect(jsonPath("$.questions[0].label").value("Comment évaluez-vous la qualité de l’accueil dans le service ?"))
                .andExpect(jsonPath("$.questions[0].type").value("INTEGER"))
                .andExpect(jsonPath("$.questions[0].required").value(true))
                .andExpect(jsonPath("$.questions[0].min").value(1))
                .andExpect(jsonPath("$.questions[0].max").value(5))

                // Q2 : choix unique, obligatoire
                .andExpect(jsonPath("$.questions[1].code").value("Q2"))
                .andExpect(jsonPath("$.questions[1].type").value("SINGLE_CHOICE"))
                .andExpect(jsonPath("$.questions[1].required").value(true))
                .andExpect(jsonPath("$.questions[1].options", contains("Oui", "Non", "Partiellement")))

                // Q3 : texte libre de 500 caractères maximum, facultatif
                .andExpect(jsonPath("$.questions[2].code").value("Q3"))
                .andExpect(jsonPath("$.questions[2].type").value("TEXT"))
                .andExpect(jsonPath("$.questions[2].required").value(false))
                .andExpect(jsonPath("$.questions[2].maxLength").value(500));
    }

    // un questionnaire inconnu renvoie une erreur 404 avec un message explicite
    @Test
    void getQuestionnaireByIdShouldReturnNotFoundWhenQuestionnaireDoesNotExist() throws Exception {
        // act & assert
        mockMvc.perform(get(QUESTIONNAIRES_URL + "/" + UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Questionnaire introuvable avec l'identifiant : " + UNKNOWN_ID));
    }

    // utilitaires

    // mêmes questions et règles que le seed
    private Questionnaire createQuestionnaire() {
        Question rating = new Question();
        rating.setCode("Q1");
        rating.setLabel("Comment évaluez-vous la qualité de l’accueil dans le service ?");
        rating.setType(QuestionType.INTEGER);
        rating.setRequired(true);
        rating.setMin(1);
        rating.setMax(5);

        Question information = new Question();
        information.setCode("Q2");
        information.setLabel("Avez-vous reçu des informations claires sur votre traitement de sortie ?");
        information.setType(QuestionType.SINGLE_CHOICE);
        information.setRequired(true);
        information.setOptions(List.of("Oui", "Non", "Partiellement"));

        Question comment = new Question();
        comment.setCode("Q3");
        comment.setLabel("Avez-vous des remarques ou des suggestions ?");
        comment.setType(QuestionType.TEXT);
        comment.setRequired(false);
        comment.setMaxLength(500);

        Questionnaire result = new Questionnaire();
        result.setTitle("Sortie d'hospitalisation");
        result.setVersion(1);
        result.setQuestions(List.of(rating, information, comment));

        return result;
    }

}