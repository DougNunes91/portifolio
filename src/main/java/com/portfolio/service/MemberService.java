package com.portfolio.service;

import com.portfolio.domain.entity.Member;
import com.portfolio.dto.request.MemberRequest;
import com.portfolio.dto.response.MemberResponse;

import java.util.List;

/**
 * Operações de membros. As consultas/criações são delegadas à API externa; os
 * métodos {@code require*} importam o membro para o modelo local de modo a
 * viabilizar os relacionamentos JPA (gerente e equipe).
 */
public interface MemberService {

    /** Cria um membro na API externa de membros. */
    MemberResponse create(MemberRequest request);

    /** Consulta um membro na API externa pelo identificador externo. */
    MemberResponse findByExternalId(Long externalId);

    /** Lista os membros cadastrados na API externa. */
    List<MemberResponse> findAll();

    /** Resolve um membro qualquer (usado para o gerente), importando-o localmente. */
    Member requireMember(Long externalId);

    /**
     * Resolve um membro garantindo que ele tenha a atribuição "funcionário"
     * (requisito para alocação em projetos), importando-o localmente.
     */
    Member requireEmployee(Long externalId);
}
