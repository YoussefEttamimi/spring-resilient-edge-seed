package com.community.aggregator.infrastructure.persistence.adapter;

import com.community.aggregator.domain.exception.EntityNotFoundException;
import com.community.aggregator.domain.model.Comment;
import com.community.aggregator.domain.port.out.CommentRepositoryPort;
import com.community.aggregator.infrastructure.persistence.entity.CommentJpaEntity;
import com.community.aggregator.infrastructure.persistence.entity.InstitutionJpaEntity;
import com.community.aggregator.infrastructure.persistence.mapper.PersistenceMapper;
import com.community.aggregator.infrastructure.persistence.repository.SpringDataCommentRepository;
import com.community.aggregator.infrastructure.persistence.repository.SpringDataInstitutionRepository;
import org.springframework.stereotype.Component;

@Component
public class CommentPersistenceAdapter implements CommentRepositoryPort {

    private final SpringDataCommentRepository commentRepository;
    private final SpringDataInstitutionRepository institutionRepository;
    private final PersistenceMapper mapper;

    public CommentPersistenceAdapter(SpringDataCommentRepository commentRepository,
                                     SpringDataInstitutionRepository institutionRepository,
                                     PersistenceMapper mapper) {
        this.commentRepository = commentRepository;
        this.institutionRepository = institutionRepository;
        this.mapper = mapper;
    }

    @Override
    public Comment save(String institutionExternalId, Comment comment) {
        InstitutionJpaEntity institution = institutionRepository
                .findByExternalId(institutionExternalId)
                .orElseThrow(() -> new EntityNotFoundException(institutionExternalId));

        CommentJpaEntity entity = new CommentJpaEntity(institution, comment.content(), comment.author());
        CommentJpaEntity saved = commentRepository.save(entity);
        return mapper.toDomain(saved);
    }
}
