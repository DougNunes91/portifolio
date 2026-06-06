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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberServiceImplTest {

    @Mock
    private MemberApiClient memberApiClient;

    @Mock
    private MemberRepository memberRepository;

    private MemberServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MemberServiceImpl(memberApiClient, memberRepository, new MemberMapper());
    }

    @Test
    @DisplayName("create delega a criação para a API externa")
    void createDelegatesToExternalApi() {
        when(memberApiClient.create(any())).thenReturn(new MemberApiResponse(10L, "Maria", "funcionário"));

        MemberResponse response = service.create(new MemberRequest("Maria", "funcionário"));

        assertThat(response).isEqualTo(new MemberResponse(10L, "Maria", "funcionário"));
        ArgumentCaptor<CreateMemberApiRequest> captor = ArgumentCaptor.forClass(CreateMemberApiRequest.class);
        verify(memberApiClient).create(captor.capture());
        assertThat(captor.getValue()).isEqualTo(new CreateMemberApiRequest("Maria", "funcionário"));
    }

    @Test
    @DisplayName("findByExternalId retorna o membro quando existe na API externa")
    void findByExternalIdReturnsMember() {
        when(memberApiClient.findById(10L)).thenReturn(Optional.of(new MemberApiResponse(10L, "Maria", "gerente")));

        assertThat(service.findByExternalId(10L)).isEqualTo(new MemberResponse(10L, "Maria", "gerente"));
    }

    @Test
    @DisplayName("findByExternalId lança ResourceNotFound quando não existe")
    void findByExternalIdNotFound() {
        when(memberApiClient.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByExternalId(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("findAll mapeia a lista retornada pela API externa")
    void findAllMapsList() {
        when(memberApiClient.findAll()).thenReturn(List.of(
                new MemberApiResponse(1L, "A", "gerente"),
                new MemberApiResponse(2L, "B", "funcionário")));

        assertThat(service.findAll()).containsExactly(
                new MemberResponse(1L, "A", "gerente"),
                new MemberResponse(2L, "B", "funcionário"));
    }

    @Test
    @DisplayName("requireEmployee importa o membro quando a atribuição é 'funcionário'")
    void requireEmployeeImportsNewMember() {
        when(memberApiClient.findById(2L)).thenReturn(Optional.of(new MemberApiResponse(2L, "Bruno", "funcionário")));
        when(memberRepository.findByExternalId(2L)).thenReturn(Optional.empty());
        when(memberRepository.save(any(Member.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Member member = service.requireEmployee(2L);

        assertThat(member.getExternalId()).isEqualTo(2L);
        assertThat(member.getName()).isEqualTo("Bruno");
        verify(memberRepository).save(any(Member.class));
    }

    @Test
    @DisplayName("requireEmployee aceita 'Funcionario' (sem acento, maiúscula)")
    void requireEmployeeAcceptsNormalizedAttribution() {
        when(memberApiClient.findById(2L)).thenReturn(Optional.of(new MemberApiResponse(2L, "Bruno", "Funcionario")));
        when(memberRepository.findByExternalId(2L)).thenReturn(Optional.empty());
        when(memberRepository.save(any(Member.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.requireEmployee(2L).getExternalId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("requireEmployee rejeita atribuição diferente de funcionário")
    void requireEmployeeRejectsNonEmployee() {
        when(memberApiClient.findById(1L)).thenReturn(Optional.of(new MemberApiResponse(1L, "Ana", "gerente")));

        assertThatThrownBy(() -> service.requireEmployee(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("funcionário");
        verify(memberRepository, never()).save(any());
    }

    @Test
    @DisplayName("requireEmployee lança ResourceNotFound quando o membro não existe")
    void requireEmployeeNotFound() {
        when(memberApiClient.findById(123L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireEmployee(123L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("requireEmployee atualiza a cópia local existente sem novo insert")
    void requireEmployeeUpdatesExistingLocalCopy() {
        when(memberApiClient.findById(2L)).thenReturn(Optional.of(new MemberApiResponse(2L, "Bruno Atualizado", "funcionário")));
        when(memberRepository.findByExternalId(2L)).thenReturn(Optional.of(new Member(2L, "Bruno Antigo", "funcionário")));

        Member member = service.requireEmployee(2L);

        assertThat(member.getName()).isEqualTo("Bruno Atualizado");
        verify(memberRepository, never()).save(any());
    }

    @Test
    @DisplayName("requireMember aceita qualquer atribuição (ex.: gerente)")
    void requireMemberAcceptsAnyAttribution() {
        when(memberApiClient.findById(1L)).thenReturn(Optional.of(new MemberApiResponse(1L, "Ana", "gerente")));
        when(memberRepository.findByExternalId(1L)).thenReturn(Optional.empty());
        when(memberRepository.save(any(Member.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Member member = service.requireMember(1L);

        assertThat(member.getAttribution()).isEqualTo("gerente");
    }
}
