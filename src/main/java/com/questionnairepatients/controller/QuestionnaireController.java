package com.questionnairepatients.controller;

import com.questionnairepatients.dto.common.ApiErrorResponseDTO;
import com.questionnairepatients.dto.questionnaire.QuestionnaireResponseDTO;
import com.questionnairepatients.service.QuestionnaireService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
            @ApiResponse(responseCode = "404", description = "Questionnaire introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class)))
    })
    public ResponseEntity<@NonNull QuestionnaireResponseDTO> getQuestionnaireById(
            @Parameter(description = "Identifiant du questionnaire",
                    schema = @Schema(type = "string", example = "660000000000000000000001"))
            @PathVariable String id) {
        return ResponseEntity.ok(questionnaireService.getQuestionnaireById(id));
    }

}