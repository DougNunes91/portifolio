package com.portfolio.mock;

import com.portfolio.mock.MockMemberStore.StoredMember;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Mock de uma <b>API REST externa</b> de membros. Em um ambiente real este
 * serviço seria mantido por terceiros; aqui ele é embarcado para viabilizar a
 * demonstração. A aplicação principal o consome via {@code RestMemberApiClient}.
 *
 * <p>Contrato: cria/consulta membros informando nome e atribuição (cargo).</p>
 */
@RestController
@RequestMapping("/mock-api/members")
@Tag(name = "API Externa de Membros (mock)",
        description = "Serviço externo simulado para cadastro/consulta de membros")
public class MockMemberController {

    private final MockMemberStore store;

    public MockMemberController(MockMemberStore store) {
        this.store = store;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StoredMember create(@Valid @RequestBody MockMemberRequest request) {
        return store.save(request.name(), request.attribution());
    }

    @GetMapping("/{id}")
    public ResponseEntity<StoredMember> findById(@PathVariable Long id) {
        return store.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<StoredMember> findAll() {
        return store.findAll();
    }

    public record MockMemberRequest(@NotBlank String name, @NotBlank String attribution) {
    }
}
