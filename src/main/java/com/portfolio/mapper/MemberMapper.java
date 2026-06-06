package com.portfolio.mapper;

import com.portfolio.client.dto.MemberApiResponse;
import com.portfolio.domain.entity.Member;
import com.portfolio.dto.response.MemberResponse;
import org.springframework.stereotype.Component;

/**
 * Conversões entre as representações de membro (entidade local, contrato da API
 * externa e DTO de resposta).
 */
@Component
public class MemberMapper {

    public MemberResponse toResponse(Member member) {
        return new MemberResponse(member.getExternalId(), member.getName(), member.getAttribution());
    }

    public MemberResponse toResponse(MemberApiResponse api) {
        return new MemberResponse(api.id(), api.name(), api.attribution());
    }

    public Member toEntity(MemberApiResponse api) {
        return new Member(api.id(), api.name(), api.attribution());
    }
}
