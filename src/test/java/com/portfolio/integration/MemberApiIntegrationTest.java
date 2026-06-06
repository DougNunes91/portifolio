package com.portfolio.integration;

import com.portfolio.dto.request.MemberRequest;
import com.portfolio.dto.response.MemberResponse;
import com.portfolio.exception.BusinessException;
import com.portfolio.service.MemberService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifica a integração real (via HTTP) entre o {@code RestMemberApiClient} e a
 * API externa mockada embarcada ({@code MockMemberController}). Sobe o servidor
 * em porta fixa para que o cliente consiga chamá-lo.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = {
                "server.port=18099",
                "member-api.base-url=http://localhost:18099/mock-api"
        })
class MemberApiIntegrationTest {

    @Autowired
    private MemberService memberService;

    @Test
    @DisplayName("Cria e consulta membros através da API externa mockada")
    void createAndQueryThroughExternalApi() {
        MemberResponse created = memberService.create(new MemberRequest("Teste Integração", "funcionário"));

        assertThat(created.id()).isNotNull();
        assertThat(created.name()).isEqualTo("Teste Integração");
        assertThat(memberService.findByExternalId(created.id()).attribution()).isEqualTo("funcionário");
        assertThat(memberService.findAll()).isNotEmpty();
    }

    @Test
    @DisplayName("A regra 'funcionário' é aplicada sobre os dados reais da API externa")
    void employeeRuleAgainstSeededData() {
        // Dados semeados no mock: id 1 = gerente, id 2 = funcionário.
        assertThat(memberService.requireEmployee(2L).getExternalId()).isEqualTo(2L);
        assertThatThrownBy(() -> memberService.requireEmployee(1L))
                .isInstanceOf(BusinessException.class);
    }
}
