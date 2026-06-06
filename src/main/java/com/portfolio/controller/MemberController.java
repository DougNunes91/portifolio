package com.portfolio.controller;

import com.portfolio.dto.request.MemberRequest;
import com.portfolio.dto.response.MemberResponse;
import com.portfolio.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints de membros. Esta API <b>não</b> persiste membros diretamente:
 * as operações são encaminhadas para a API REST externa (mockada) de membros.
 */
@RestController
@RequestMapping("/api/members")
@Tag(name = "Membros", description = "Cadastro/consulta de membros via API externa (mockada)")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria um membro na API externa (nome e atribuição)")
    public MemberResponse create(@Valid @RequestBody MemberRequest request) {
        return memberService.create(request);
    }

    @GetMapping("/{externalId}")
    @Operation(summary = "Consulta um membro pelo identificador externo")
    public MemberResponse findByExternalId(@PathVariable Long externalId) {
        return memberService.findByExternalId(externalId);
    }

    @GetMapping
    @Operation(summary = "Lista os membros cadastrados na API externa")
    public List<MemberResponse> findAll() {
        return memberService.findAll();
    }
}
