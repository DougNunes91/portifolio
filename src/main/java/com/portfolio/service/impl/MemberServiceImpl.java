package com.portfolio.service.impl;

import com.portfolio.client.MemberApiClient;
import com.portfolio.client.dto.CreateMemberApiRequest;
import com.portfolio.client.dto.MemberApiResponse;
import com.portfolio.domain.entity.Member;
import com.portfolio.dto.request.MemberRequest;
import com.portfolio.dto.response.MemberResponse;
import com.portfolio.exception.BusinessException;
import com.portfolio.exception.ResourceNotFoundException;
import com.portfolio.mapper.MemberMapper;
import com.portfolio.repository.MemberRepository;
import com.portfolio.service.MemberService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
public class MemberServiceImpl implements MemberService {

    /** Atribuição (normalizada, sem acento) exigida para alocação em projetos. */
    private static final String EMPLOYEE_ATTRIBUTION = "funcionario";

    private final MemberApiClient memberApiClient;
    private final MemberRepository memberRepository;
    private final MemberMapper memberMapper;

    public MemberServiceImpl(MemberApiClient memberApiClient,
                             MemberRepository memberRepository,
                             MemberMapper memberMapper) {
        this.memberApiClient = memberApiClient;
        this.memberRepository = memberRepository;
        this.memberMapper = memberMapper;
    }

    @Override
    public MemberResponse create(MemberRequest request) {
        MemberApiResponse created = memberApiClient.create(
                new CreateMemberApiRequest(request.name(), request.attribution()));
        return memberMapper.toResponse(created);
    }

    @Override
    public MemberResponse findByExternalId(Long externalId) {
        return memberMapper.toResponse(fetchExternal(externalId));
    }

    @Override
    public List<MemberResponse> findAll() {
        return memberApiClient.findAll().stream()
                .map(memberMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public Member requireMember(Long externalId) {
        return importLocally(fetchExternal(externalId));
    }

    @Override
    @Transactional
    public Member requireEmployee(Long externalId) {
        MemberApiResponse api = fetchExternal(externalId);
        if (!isEmployee(api.attribution())) {
            throw new BusinessException(
                    ("Apenas membros com a atribuição 'funcionário' podem ser alocados a projetos. "
                            + "O membro %d possui a atribuição '%s'.").formatted(externalId, api.attribution()));
        }
        return importLocally(api);
    }

    private MemberApiResponse fetchExternal(Long externalId) {
        return memberApiClient.findById(externalId)
                .orElseThrow(() -> ResourceNotFoundException.of("Membro", externalId));
    }

    /** Cria/atualiza a cópia local do membro para suportar os relacionamentos JPA. */
    private Member importLocally(MemberApiResponse api) {
        return memberRepository.findByExternalId(api.id())
                .map(existing -> {
                    existing.setName(api.name());
                    existing.setAttribution(api.attribution());
                    return existing;
                })
                .orElseGet(() -> memberRepository.save(memberMapper.toEntity(api)));
    }

    private boolean isEmployee(String attribution) {
        if (attribution == null) {
            return false;
        }
        String normalized = Normalizer.normalize(attribution.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        return EMPLOYEE_ATTRIBUTION.equals(normalized);
    }
}
