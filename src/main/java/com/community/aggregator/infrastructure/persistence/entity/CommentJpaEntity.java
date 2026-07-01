package com.community.aggregator.infrastructure.persistence.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "comment", indexes = {
        @Index(name = "idx_comment_institution_id", columnList = "institution_id")
})
public class CommentJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "institution_id", nullable = false)
    private InstitutionJpaEntity institution;

    @Column(nullable = false, length = 2000)
    private String content;

    @Column(nullable = false, length = 255)
    private String author;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected CommentJpaEntity() {}

    public CommentJpaEntity(InstitutionJpaEntity institution, String content, String author) {
        this.institution = institution;
        this.content = content;
        this.author = author;
    }

    public Long getId() { return id; }
    public InstitutionJpaEntity getInstitution() { return institution; }
    public String getContent() { return content; }
    public String getAuthor() { return author; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
