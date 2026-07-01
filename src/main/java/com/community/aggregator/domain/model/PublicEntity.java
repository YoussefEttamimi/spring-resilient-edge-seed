package com.community.aggregator.domain.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Core domain object representing a public institution.
 *
 * Identity is defined by {@code externalId} (the business key from the external API),
 * NOT by the database surrogate id. This prevents duplicates in HashSet/HashMap and
 * avoids subtle comparison bugs when the same institution appears in multiple collections.
 *
 * Senior note: using a database-generated id for equals/hashCode would break collections
 * for transient entities (id == null before persist) and create ghost duplicates for
 * detached entities.
 */
public class PublicEntity {

    private final String externalId;
    private String name;
    private String description;
    private String category;
    private boolean favorite;
    private List<Comment> comments = new ArrayList<>();

    public PublicEntity(String externalId, String name, String description, String category) {
        this.externalId = Objects.requireNonNull(externalId, "externalId must not be null");
        this.name = name;
        this.description = description;
        this.category = category;
    }

    // ── Business-key equality ────────────────────────────────────────────────

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PublicEntity that)) return false;
        return Objects.equals(externalId, that.externalId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(externalId);
    }

    @Override
    public String toString() {
        return "PublicEntity{externalId='%s', name='%s', favorite=%s}".formatted(externalId, name, favorite);
    }

    // ── Accessors ────────────────────────────────────────────────────────────

    public String getExternalId() { return externalId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; }

    public List<Comment> getComments() { return List.copyOf(comments); }

    public void setComments(List<Comment> comments) {
        this.comments = new ArrayList<>(comments);
    }

    public void addComment(Comment comment) {
        this.comments.add(comment);
    }
}
