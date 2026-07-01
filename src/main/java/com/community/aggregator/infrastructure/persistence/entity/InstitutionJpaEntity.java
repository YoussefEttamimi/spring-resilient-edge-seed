package com.community.aggregator.infrastructure.persistence.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA entity — lives ONLY in the infrastructure layer.
 * The domain model (PublicEntity) is kept free of JPA annotations.
 *
 * Schema is owned by Liquibase; Hibernate ddl-auto=validate will check
 * that this mapping matches the Liquibase-created table at startup.
 */
@Entity
@Table(name = "institution")
public class InstitutionJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id", nullable = false, unique = true, length = 255)
    private String externalId;

    @Column(nullable = false, length = 500)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(length = 100)
    private String category;

    @Column(nullable = false)
    private boolean favorite = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * LAZY by default — comments are NOT fetched unless explicitly requested.
     * Use @EntityGraph in the repository to load them in a single JOIN when needed.
     * Without @EntityGraph, accessing this collection inside a transaction
     * triggers one extra SELECT per institution (the classic N+1 problem).
     */
    @OneToMany(mappedBy = "institution", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<CommentJpaEntity> comments = new ArrayList<>();

    protected InstitutionJpaEntity() {}

    public InstitutionJpaEntity(String externalId, String name, String description, String category) {
        this.externalId = externalId;
        this.name = name;
        this.description = description;
        this.category = category;
    }

    public Long getId() { return id; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public List<CommentJpaEntity> getComments() { return comments; }
}
