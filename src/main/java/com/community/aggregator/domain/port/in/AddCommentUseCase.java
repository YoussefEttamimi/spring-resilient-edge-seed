package com.community.aggregator.domain.port.in;

import com.community.aggregator.domain.model.Comment;

public interface AddCommentUseCase {

    Comment addComment(String externalId, String content, String author);
}
