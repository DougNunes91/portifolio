package com.portfolio.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Dados para atualização dos atributos de um projeto.
 *
 * <p>Status e membros não são alterados por aqui: existem endpoints dedicados
 * para a transição de status e para a alocação/remoção de membros.</p>
 */
public record ProjectUpdateRequest(

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
        String name,

        @NotNull(message = "A data de início é obrigatória")
        LocalDate startDate,

        @NotNull(message = "A previsão de término é obrigatória")
        LocalDate expectedEndDate,

        @NotNull(message = "O orçamento total é obrigatório")
        @DecimalMin(value = "0.0", inclusive = false, message = "O orçamento total deve ser positivo")
        @Digits(integer = 17, fraction = 2, message = "Orçamento inválido")
        BigDecimal totalBudget,

        @Size(max = 2000, message = "A descrição deve ter no máximo 2000 caracteres")
        String description,

        @Schema(description = "Identificador do gerente na API externa de membros")
        @NotNull(message = "O gerente responsável é obrigatório")
        Long managerId) {
}
