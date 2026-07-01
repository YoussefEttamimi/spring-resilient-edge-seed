package com.community.aggregator.application;

import com.community.aggregator.domain.exception.EntityNotFoundException;
import com.community.aggregator.domain.model.InstitutionSummary;
import com.community.aggregator.domain.model.PublicEntity;
import com.community.aggregator.domain.port.in.QueryPublicEntitiesUseCase;
import com.community.aggregator.domain.port.out.InstitutionRepositoryPort;
import com.community.aggregator.domain.port.out.PublicEntityProvider;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Use-case implementation: query public entities.
 *
 * DI by constructor (Senior practice): fields are final, immutable after construction,
 * and the bean is trivially testable without a Spring container.
 *
 * @Transactional note: do NOT call listAll() or getByExternalId() from another
 * @Transactional method within THIS class — Spring's AOP proxy would bypass the
 * transaction interceptor on self-invocation.
 */
@Service
@Transactional(readOnly = true)
public class QueryPublicEntitiesService implements QueryPublicEntitiesUseCase {

    private final PublicEntityProvider publicEntityProvider;
    private final InstitutionRepositoryPort institutionRepository;

    public QueryPublicEntitiesService(
            PublicEntityProvider publicEntityProvider,
            InstitutionRepositoryPort institutionRepository) {
        this.publicEntityProvider = publicEntityProvider;
        this.institutionRepository = institutionRepository;
    }

    /**
     * Fetches all institutions from the external API, then merges favorite status
     * from the local DB in a SINGLE query (via DTO projection) to avoid N+1.
     *
     * Cache "institutions-list" is evicted whenever a favorite is toggled.
     */
    @Override
    @Cacheable("institutions-list")
    public List<InstitutionSummary> listAll() {
        List<PublicEntity> fromApi = publicEntityProvider.fetchAll();

        // One query for ALL local summaries — never N queries for N institutions.
        Map<String, InstitutionSummary> localByExternalId = institutionRepository
                .findAllSummaries()
                .stream()
                .collect(Collectors.toMap(InstitutionSummary::externalId, Function.identity()));

        return fromApi.stream()
                .map(entity -> {
                    InstitutionSummary local = localByExternalId.get(entity.getExternalId());
                    boolean fav = local != null && local.favorite();
                    return new InstitutionSummary(
                            entity.getExternalId(),
                            entity.getName(),
                            entity.getCategory(),
                            fav
                    );
                })
                .toList();
    }

    /**
     * Returns full entity: live data from API merged with local favorite + comments.
     * Comments are loaded via @EntityGraph (single JOIN query, no N+1).
     */
    @Override
    public PublicEntity getByExternalId(String externalId) {
        PublicEntity apiEntity = publicEntityProvider.fetchById(externalId)
                .orElseThrow(() -> new EntityNotFoundException(externalId));

        institutionRepository.findByExternalIdWithComments(externalId).ifPresent(local -> {
            apiEntity.setFavorite(local.isFavorite());
            apiEntity.setComments(local.getComments());
        });

        return apiEntity;
    }
}
