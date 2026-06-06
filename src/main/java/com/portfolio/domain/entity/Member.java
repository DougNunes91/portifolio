package com.portfolio.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.Objects;

/**
 * Representação local (cache) de um membro cujo cadastro é mantido por uma API
 * REST externa. O membro nunca é criado diretamente neste sistema: ele é
 * importado da API externa no momento em que passa a ser referenciado por um
 * projeto (como gerente ou como integrante da equipe).
 *
 * <p>O campo {@code externalId} corresponde ao identificador do membro na API
 * externa e é a chave de negócio da entidade.</p>
 */
@Entity
@Table(name = "members", uniqueConstraints = @UniqueConstraint(columnNames = "external_id"))
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id", nullable = false, unique = true)
    private Long externalId;

    @Column(nullable = false)
    private String name;

    /** Atribuição/cargo do membro (ex.: "funcionário", "gerente"). */
    @Column(nullable = false)
    private String attribution;

    protected Member() {
        // exigido pelo JPA
    }

    public Member(Long externalId, String name, String attribution) {
        this.externalId = externalId;
        this.name = name;
        this.attribution = attribution;
    }

    public Long getId() {
        return id;
    }

    public Long getExternalId() {
        return externalId;
    }

    public void setExternalId(Long externalId) {
        this.externalId = externalId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAttribution() {
        return attribution;
    }

    public void setAttribution(String attribution) {
        this.attribution = attribution;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Member other)) {
            return false;
        }
        return externalId != null && externalId.equals(other.externalId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(externalId);
    }
}
