package com.community.aggregator.domain.port.out;

import com.community.aggregator.domain.model.InstitutionSummary;
import com.community.aggregator.domain.model.PublicEntity;

import java.util.List;
import java.util.Optional;

/**
 * Output port: abstracts local persistence of institution enrichments.
 * The infrastructure adapter (InstitutionPersistenceAdapter) implements this.
 */
public interface InstitutionRepositoryPort {

    Optional<PublicEntity> findByExternalId(String externalId);

    /** Uses @EntityGraph internally to load comments in a single JOIN query (avoids N+1). */
    Optional<PublicEntity> findByExternalIdWithComments(String externalId);

    /** Uses a DTO projection to fetch only summary fields — avoids loading comments on list views. */
    List<InstitutionSummary> findAllSummaries();

    PublicEntity save(PublicEntity entity);

    boolean existsByExternalId(String externalId);
}
