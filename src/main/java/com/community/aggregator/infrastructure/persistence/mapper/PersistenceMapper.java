package com.community.aggregator.infrastructure.persistence.mapper;

import com.community.aggregator.domain.model.Comment;
import com.community.aggregator.domain.model.PublicEntity;
import com.community.aggregator.infrastructure.persistence.entity.CommentJpaEntity;
import com.community.aggregator.infrastructure.persistence.entity.InstitutionJpaEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PersistenceMapper {

    public PublicEntity toDomain(InstitutionJpaEntity entity) {
        PublicEntity domain = new PublicEntity(
                entity.getExternalId(),
                entity.getName(),
                entity.getDescription(),
                entity.getCategory()
        );
        domain.setFavorite(entity.isFavorite());
        List<Comment> comments = entity.getComments()
                .stream()
                .map(this::toDomain)
                .toList();
        domain.setComments(comments);
        return domain;
    }

    public InstitutionJpaEntity toEntity(PublicEntity domain) {
        InstitutionJpaEntity entity = new InstitutionJpaEntity(
                domain.getExternalId(),
                domain.getName(),
                domain.getDescription(),
                domain.getCategory()
        );
        entity.setFavorite(domain.isFavorite());
        return entity;
    }

    public Comment toDomain(CommentJpaEntity entity) {
        return new Comment(
                entity.getId(),
                entity.getInstitution().getExternalId(),
                entity.getContent(),
                entity.getAuthor(),
                entity.getCreatedAt()
        );
    }
}
