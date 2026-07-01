package com.community.aggregator.infrastructure.persistence;

import com.community.aggregator.infrastructure.persistence.entity.CommentJpaEntity;
import com.community.aggregator.infrastructure.persistence.entity.InstitutionJpaEntity;
import com.community.aggregator.infrastructure.persistence.projection.InstitutionSummaryProjection;
import com.community.aggregator.infrastructure.persistence.repository.SpringDataCommentRepository;
import com.community.aggregator.infrastructure.persistence.repository.SpringDataInstitutionRepository;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * @DataJpaTest loads only the JPA slice: entities, repositories, and an embedded H2 DB.
 * Liquibase migrations run automatically because liquibase-core is on the classpath.
 * ddl-auto=validate checks that entity mappings match the Liquibase-created schema.
 *
 * Key educational goal: demonstrate the N+1 problem and its solutions.
 *
 *   Without @EntityGraph: loading N institutions in a loop where each access to
 *   entity.getComments() fires a separate SELECT → 1 + N queries total.
 *
 *   With @EntityGraph: one single LEFT JOIN query hydrates institutions + comments.
 *
 *   With DTO projection: only summary columns are fetched; comments are never touched.
 */
@DataJpaTest
@ActiveProfiles("test")
@DisplayName("InstitutionRepository — @EntityGraph and DTO projection tests")
class InstitutionRepositoryTest {

    @Autowired
    private SpringDataInstitutionRepository institutionRepo;

    @Autowired
    private SpringDataCommentRepository commentRepo;

    @Autowired
    private TestEntityManager em;

    @Autowired
    private EntityManagerFactory emf;

    private Statistics stats;

    @BeforeEach
    void clearStats() {
        stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
    }

    private InstitutionJpaEntity saved(String externalId, String name) {
        InstitutionJpaEntity e = new InstitutionJpaEntity(externalId, name, "Desc", "g1");
        return institutionRepo.save(e);
    }

    @Test
    @DisplayName("findAllProjectedBy issues a single query and returns only summary fields")
    void dtoProjection_singleQuery() {
        saved("p-10", "Institution A");
        saved("p-11", "Institution B");
        em.flush();
        em.clear();
        stats.clear();

        List<InstitutionSummaryProjection> summaries = institutionRepo.findAllProjectedBy();

        assertThat(summaries).hasSizeGreaterThanOrEqualTo(2);
        // Only 1 SELECT issued — no lazy-load side-effects
        // (Seed data from Liquibase adds 3 rows, so >= 5 total)
        assertThat(stats.getQueryExecutionCount()).isEqualTo(1L);
    }

    @Test
    @DisplayName("findWithCommentsByExternalId loads institution + comments in ONE query (@EntityGraph)")
    void entityGraph_singleJoinQuery() {
        InstitutionJpaEntity institution = saved("p-20", "Hospital Central");
        commentRepo.save(new CommentJpaEntity(institution, "Great staff", "Alice"));
        commentRepo.save(new CommentJpaEntity(institution, "Clean facilities", "Bob"));
        em.flush();
        em.clear();
        stats.clear();

        Optional<InstitutionJpaEntity> result =
                institutionRepo.findWithCommentsByExternalId("p-20");

        assertThat(result).isPresent();
        // Access the LAZY collection — without @EntityGraph this would fire a 2nd query
        assertThat(result.get().getComments()).hasSize(2);

        // @EntityGraph: still only 1 query (LEFT JOIN) even after accessing comments
        assertThat(stats.getQueryExecutionCount()).isEqualTo(1L);
    }

    @Test
    @DisplayName("existsByExternalId returns true for a persisted institution")
    void existsByExternalId_returnsTrueWhenPresent() {
        saved("p-30", "Test Institution");
        em.flush();
        em.clear();

        assertThat(institutionRepo.existsByExternalId("p-30")).isTrue();
        assertThat(institutionRepo.existsByExternalId("p-999")).isFalse();
    }

    @Test
    @DisplayName("favorite flag is persisted and retrieved correctly")
    void favoriteFlag_persistedCorrectly() {
        InstitutionJpaEntity e = saved("p-40", "Favorite Test");
        e.setFavorite(true);
        institutionRepo.save(e);
        em.flush();
        em.clear();

        Optional<InstitutionJpaEntity> found = institutionRepo.findByExternalId("p-40");
        assertThat(found).isPresent().map(InstitutionJpaEntity::isFavorite).hasValue(true);
    }
}
