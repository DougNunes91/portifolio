package com.portfolio.client.impl;

import com.portfolio.client.MemberApiClient;
import com.portfolio.client.dto.CreateMemberApiRequest;
import com.portfolio.client.dto.MemberApiResponse;
import com.portfolio.exception.ExternalServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;

/**
 * Adaptador HTTP (via {@link RestClient}) para a API REST externa de membros.
 * O endereço base é configurável por {@code member-api.base-url}.
 */
@Component
public class RestMemberApiClient implements MemberApiClient {

    private static final ParameterizedTypeReference<List<MemberApiResponse>> LIST_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public RestMemberApiClient(RestClient.Builder builder,
                               @Value("${member-api.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @Override
    public MemberApiResponse create(CreateMemberApiRequest request) {
        try {
            return restClient.post()
                    .uri("/members")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(MemberApiResponse.class);
        } catch (RestClientException ex) {
            throw new ExternalServiceException("Falha ao criar membro na API externa de membros", ex);
        }
    }

    @Override
    public Optional<MemberApiResponse> findById(Long id) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/members/{id}", id)
                    .retrieve()
                    .body(MemberApiResponse.class));
        } catch (HttpClientErrorException.NotFound ex) {
            return Optional.empty();
        } catch (RestClientException ex) {
            throw new ExternalServiceException("Falha ao consultar membro na API externa de membros", ex);
        }
    }

    @Override
    public List<MemberApiResponse> findAll() {
        try {
            List<MemberApiResponse> body = restClient.get()
                    .uri("/members")
                    .retrieve()
                    .body(LIST_TYPE);
            return body != null ? body : List.of();
        } catch (RestClientException ex) {
            throw new ExternalServiceException("Falha ao listar membros na API externa de membros", ex);
        }
    }
}
