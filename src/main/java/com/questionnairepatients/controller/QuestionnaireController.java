package com.questionnairepatients.controller;

import com.questionnairepatients.dto.questionnaire.QuestionnaireResponseDTO;
import com.questionnairepatients.service.QuestionnaireService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.jspecify.annotations.NonNull;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * Contrôleur REST de consultation des questionnaires.
 * Expose la route permettant de consulter un questionnaire et ses questions.
 */
@RestController
@RequestMapping("/questionnaires")
@Tag(name = "Questionnaires", description = "Consultation des questionnaires")
@Validated
public class QuestionnaireController {

    private final QuestionnaireService questionnaireService;

    public QuestionnaireController(QuestionnaireService questionnaireService) {
        this.questionnaireService = questionnaireService;
    }

    // consulte un questionnaire à partir de son identifiant
    @GetMapping("/{id}")
    @Operation(
            summary = "Consulter un questionnaire",
            description = "Renvoie un questionnaire avec ses questions et les règles de réponse de chacune."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Questionnaire trouvé"),
            @ApiResponse(responseCode = "404", description = "Questionnaire introuvable")
    })
    public ResponseEntity<@NonNull QuestionnaireResponseDTO> getQuestionnaireById(
            @PathVariable String id) {
        return ResponseEntity.ok(questionnaireService.getQuestionnaireById(id));
    }

}