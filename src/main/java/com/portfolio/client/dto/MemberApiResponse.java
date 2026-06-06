package com.portfolio.client.dto;

/**
 * Representação de um membro conforme retornado pela API externa de membros.
 */
public record MemberApiResponse(Long id, String name, String attribution) {
}
