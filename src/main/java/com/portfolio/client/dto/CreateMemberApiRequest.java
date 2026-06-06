package com.portfolio.client.dto;

/**
 * Corpo enviado à API externa para criação de um membro.
 */
public record CreateMemberApiRequest(String name, String attribution) {
}
