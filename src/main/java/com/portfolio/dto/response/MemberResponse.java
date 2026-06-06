package com.portfolio.dto.response;

/**
 * Representação de um membro exposta pela API. O campo {@code id} corresponde
 * ao identificador do membro na API externa.
 */
public record MemberResponse(Long id, String name, String attribution) {
}
