package com.portfolio.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Solicitação de alocação de membros a um projeto. Os identificadores
 * referem-se aos membros na API externa.
 */
public record MemberAllocationRequest(

        @Schema(example = "[2, 3]", description = "Identificadores externos dos membros a alocar")
        @NotEmpty(message = "Informe ao menos 1 membro para alocar")
        @Size(max = 10, message = "Não é permitido alocar mais de 10 membros por requisição")
        List<Long> memberIds) {
}
