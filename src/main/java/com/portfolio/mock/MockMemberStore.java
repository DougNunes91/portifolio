package com.portfolio.mock;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Armazenamento em memória que simula a base de dados de um serviço externo de
 * membros. Faz parte do <b>mock</b> da API externa e é totalmente independente
 * da persistência (JPA) da aplicação principal.
 */
@Component
public class MockMemberStore {

    private final Map<Long, StoredMember> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @PostConstruct
    void seed() {
        save("Ana Lima", "gerente");
        save("Bruno Costa", "funcionário");
        save("Carla Dias", "funcionário");
        save("Diego Reis", "funcionário");
        save("Eva Nunes", "estagiário");
    }

    public StoredMember save(String name, String attribution) {
        long id = sequence.incrementAndGet();
        StoredMember member = new StoredMember(id, name, attribution);
        store.put(id, member);
        return member;
    }

    public Optional<StoredMember> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<StoredMember> findAll() {
        return new ArrayList<>(store.values());
    }

    public record StoredMember(Long id, String name, String attribution) {
    }
}
