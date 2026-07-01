package com.community.aggregator.application;

import com.community.aggregator.domain.exception.EntityNotFoundException;
import com.community.aggregator.domain.model.Comment;
import com.community.aggregator.domain.port.in.AddCommentUseCase;
import com.community.aggregator.domain.port.out.CommentRepositoryPort;
import com.community.aggregator.domain.port.out.InstitutionRepositoryPort;
import com.community.aggregator.domain.port.out.ObservabilityPort;
import com.community.aggregator.domain.port.out.PublicEntityProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Use-case implementation: add a user comment to an institution.
 *
 * @Transactional note: institutionRepository and commentRepository are separate beans,
 * so calling their methods here does NOT suffer from the self-invocation proxy problem.
 * Both writes participate in the same transaction opened by this method.
 */
@Service
public class CommentService implements AddCommentUseCase {

    private final InstitutionRepositoryPort institutionRepository;
    private final CommentRepositoryPort commentRepository;
    private final PublicEntityProvider publicEntityProvider;
    private final ObservabilityPort observability;

    public CommentService(
            InstitutionRepositoryPort institutionRepository,
            CommentRepositoryPort commentRepository,
            PublicEntityProvider publicEntityProvider,
            ObservabilityPort observability) {
        this.institutionRepository = institutionRepository;
        this.commentRepository = commentRepository;
        this.publicEntityProvider = publicEntityProvider;
        this.observability = observability;
    }

    @Override
    @Transactional
    public Comment addComment(String externalId, String content, String author) {
        if (!institutionRepository.existsByExternalId(externalId)) {
            // First interaction with this institution: persist a local record
            publicEntityProvider.fetchById(externalId)
                    .ifPresentOrElse(
                            institutionRepository::save,
                            () -> { throw new EntityNotFoundException(externalId); }
                    );
        }

        Comment comment = new Comment(null, externalId, content, author, null);
        Comment saved = commentRepository.save(externalId, comment);
        observability.recordSuccess();
        return saved;
    }
}
