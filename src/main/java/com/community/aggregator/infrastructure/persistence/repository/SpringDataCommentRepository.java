package com.community.aggregator.infrastructure.persistence.repository;

import com.community.aggregator.infrastructure.persistence.entity.CommentJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataCommentRepository extends JpaRepository<CommentJpaEntity, Long> {
}
