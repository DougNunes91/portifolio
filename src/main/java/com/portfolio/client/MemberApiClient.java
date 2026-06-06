package com.portfolio.client;

import com.portfolio.client.dto.CreateMemberApiRequest;
import com.portfolio.client.dto.MemberApiResponse;

import java.util.List;
import java.util.Optional;

/**
 * Porta de acesso à API REST externa (mockada) responsável pelo cadastro e
 * consulta de membros. A aplicação não persiste membros diretamente: toda
 * criação/consulta é delegada a este cliente.
 */
public interface MemberApiClient {

    MemberApiResponse create(CreateMemberApiRequest request);

    Optional<MemberApiResponse> findById(Long id);

    List<MemberApiResponse> findAll();
}
