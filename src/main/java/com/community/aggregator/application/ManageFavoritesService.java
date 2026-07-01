package com.community.aggregator.application;

import com.community.aggregator.domain.exception.EntityNotFoundException;
import com.community.aggregator.domain.model.PublicEntity;
import com.community.aggregator.domain.port.in.ManageFavoritesUseCase;
import com.community.aggregator.domain.port.out.InstitutionRepositoryPort;
import com.community.aggregator.domain.port.out.ObservabilityPort;
import com.community.aggregator.domain.port.out.PublicEntityProvider;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Use-case implementation: toggle an institution's favorite flag.
 *
 * @CacheEvict("institutions-list") ensures the cached list is invalidated after
 * a favorite change so the next listAll() reflects updated data.
 */
@Service
public class ManageFavoritesService implements ManageFavoritesUseCase {

    private final InstitutionRepositoryPort institutionRepository;
    private final PublicEntityProvider publicEntityProvider;
    private final ObservabilityPort observability;

    public ManageFavoritesService(
            InstitutionRepositoryPort institutionRepository,
            PublicEntityProvider publicEntityProvider,
            ObservabilityPort observability) {
        this.institutionRepository = institutionRepository;
        this.publicEntityProvider = publicEntityProvider;
        this.observability = observability;
    }

    @Override
    @Transactional
    @CacheEvict(value = "institutions-list", allEntries = true)
    public PublicEntity toggleFavorite(String externalId) {
        PublicEntity entity = institutionRepository.findByExternalId(externalId)
                .orElseGet(() -> publicEntityProvider.fetchById(externalId)
                        .orElseThrow(() -> new EntityNotFoundException(externalId)));

        entity.setFavorite(!entity.isFavorite());

        PublicEntity saved = institutionRepository.save(entity);
        observability.recordSuccess();
        return saved;
    }
}
