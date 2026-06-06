package com.portfolio.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados para criação de um membro na API externa (mockada).
 */
public record MemberRequest(

        @Schema(example = "Maria Souza")
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
        String name,

        @Schema(example = "funcionário", description = "Atribuição/cargo do membro")
        @NotBlank(message = "A atribuição é obrigatória")
        @Size(max = 60, message = "A atribuição deve ter no máximo 60 caracteres")
        String attribution) {
}
