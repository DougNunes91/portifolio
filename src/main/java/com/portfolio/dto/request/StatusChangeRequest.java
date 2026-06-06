package com.portfolio.dto.request;

import com.portfolio.domain.enums.ProjectStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Solicitação de mudança de status de um projeto.
 */
public record StatusChangeRequest(

        @Schema(example = "ANALISE_REALIZADA", description = "Novo status desejado")
        @NotNull(message = "O novo status é obrigatório")
        ProjectStatus status) {
}
