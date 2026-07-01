package com.community.aggregator.domain.port.out;

import com.community.aggregator.domain.model.Comment;

public interface CommentRepositoryPort {

    Comment save(String institutionExternalId, Comment comment);
}
