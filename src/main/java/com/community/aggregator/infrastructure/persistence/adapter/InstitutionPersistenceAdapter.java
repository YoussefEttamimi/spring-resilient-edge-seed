package com.community.aggregator.infrastructure.persistence.adapter;

import com.community.aggregator.domain.exception.EntityNotFoundException;
import com.community.aggregator.domain.model.InstitutionSummary;
import com.community.aggregator.domain.model.PublicEntity;
import com.community.aggregator.domain.port.out.InstitutionRepositoryPort;
import com.community.aggregator.infrastructure.persistence.entity.InstitutionJpaEntity;
import com.community.aggregator.infrastructure.persistence.mapper.PersistenceMapper;
import com.community.aggregator.infrastructure.persistence.repository.SpringDataInstitutionRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class InstitutionPersistenceAdapter implements InstitutionRepositoryPort {

    private final SpringDataInstitutionRepository repository;
    private final PersistenceMapper mapper;

    public InstitutionPersistenceAdapter(SpringDataInstitutionRepository repository,
                                         PersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<PublicEntity> findByExternalId(String externalId) {
        return repository.findByExternalId(externalId).map(mapper::toDomain);
    }

    /**
     * @EntityGraph loads comments in a single JOIN — see SpringDataInstitutionRepository.
     * This is the key anti-N+1 technique: one query instead of 1 + N.
     */
    @Override
    public Optional<PublicEntity> findByExternalIdWithComments(String externalId) {
        return repository.findWithCommentsByExternalId(externalId).map(mapper::toDomain);
    }

    /**
     * DTO projection — only summary fields are fetched from the DB.
     * Comments and description are never loaded, making list queries efficient.
     */
    @Override
    public List<InstitutionSummary> findAllSummaries() {
        return repository.findAllProjectedBy()
                .stream()
                .map(p -> new InstitutionSummary(
                        p.getExternalId(),
                        p.getName(),
                        p.getCategory(),
                        p.isFavorite()))
                .toList();
    }

    @Override
    public PublicEntity save(PublicEntity domain) {
        Optional<InstitutionJpaEntity> existing = repository.findByExternalId(domain.getExternalId());

        InstitutionJpaEntity entity = existing.orElseGet(() -> mapper.toEntity(domain));

        if (existing.isPresent()) {
            entity.setName(domain.getName());
            entity.setDescription(domain.getDescription());
            entity.setCategory(domain.getCategory());
            entity.setFavorite(domain.isFavorite());
        }

        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public boolean existsByExternalId(String externalId) {
        return repository.existsByExternalId(externalId);
    }
}
