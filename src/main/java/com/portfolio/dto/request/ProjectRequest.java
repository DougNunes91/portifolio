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
 * Dados para criação de um projeto.
 *
 * <p>O status não é informado na criação: todo projeto novo nasce em
 * {@code EM_ANALISE}. A data real de término é definida automaticamente no
 * encerramento, e os membros são alocados por endpoint específico.</p>
 */
public record ProjectRequest(

        @Schema(example = "Modernização do ERP")
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
        String name,

        @Schema(example = "2026-01-10")
        @NotNull(message = "A data de início é obrigatória")
        LocalDate startDate,

        @Schema(example = "2026-04-10")
        @NotNull(message = "A previsão de término é obrigatória")
        LocalDate expectedEndDate,

        @Schema(example = "85000.00")
        @NotNull(message = "O orçamento total é obrigatório")
        @DecimalMin(value = "0.0", inclusive = false, message = "O orçamento total deve ser positivo")
        @Digits(integer = 17, fraction = 2, message = "Orçamento inválido")
        BigDecimal totalBudget,

        @Schema(example = "Substituição do sistema legado por uma nova plataforma.")
        @Size(max = 2000, message = "A descrição deve ter no máximo 2000 caracteres")
        String description,

        @Schema(example = "1", description = "Identificador do gerente na API externa de membros")
        @NotNull(message = "O gerente responsável é obrigatório")
        Long managerId) {
}
