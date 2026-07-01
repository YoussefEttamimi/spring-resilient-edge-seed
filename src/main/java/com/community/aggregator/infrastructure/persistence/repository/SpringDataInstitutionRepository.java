package com.community.aggregator.infrastructure.persistence.repository;

import com.community.aggregator.infrastructure.persistence.entity.InstitutionJpaEntity;
import com.community.aggregator.infrastructure.persistence.projection.InstitutionSummaryProjection;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SpringDataInstitutionRepository extends JpaRepository<InstitutionJpaEntity, Long> {

    Optional<InstitutionJpaEntity> findByExternalId(String externalId);

    boolean existsByExternalId(String externalId);

    /**
     * Loads institution WITH its comments in a single LEFT JOIN query.
     *
     * Without @EntityGraph: accessing entity.getComments() inside a transaction
     * fires one extra SELECT per entity = N+1 queries for a list of N institutions.
     * With @EntityGraph: Hibernate generates a single LEFT OUTER JOIN and hydrates
     * the collection in one round-trip.
     */
    @EntityGraph(attributePaths = "comments")
    Optional<InstitutionJpaEntity> findWithCommentsByExternalId(String externalId);

    /**
     * DTO projection query — Spring Data generates:
     *   SELECT external_id, name, category, favorite FROM institution
     * Only the projected columns are fetched; comments are never touched.
     */
    List<InstitutionSummaryProjection> findAllProjectedBy();
}
