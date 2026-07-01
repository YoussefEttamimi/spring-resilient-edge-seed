package com.community.aggregator.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for PublicEntity domain model.
 *
 * Key concept: equals/hashCode by BUSINESS KEY (externalId), not by DB surrogate id.
 *
 * If we used the default Object.equals (reference equality), two PublicEntity objects
 * representing the same real-world institution but created by different code paths
 * would be treated as different — causing ghost duplicates in HashSet/HashMap.
 *
 * If we used the DB-generated id for equals/hashCode, transient entities (id=null)
 * would ALL be equal, and detached entities compared after a session closes might
 * disagree on identity. Both are production bugs we've seen in real projects.
 */
@DisplayName("PublicEntity — business-key equality")
class PublicEntityTest {

    @Test
    @DisplayName("Two instances with the same externalId must be considered equal")
    void sameExternalId_equalsTrue() {
        PublicEntity a = new PublicEntity("post-42", "Hospital A", "Desc", "group-1");
        PublicEntity b = new PublicEntity("post-42", "Hospital B — different name", null, "group-2");

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("Two instances with different externalIds must NOT be equal")
    void differentExternalId_notEqual() {
        PublicEntity a = new PublicEntity("post-1", "Hospital A", null, null);
        PublicEntity b = new PublicEntity("post-2", "Hospital A", null, null);

        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("HashSet deduplicates by externalId — same id inserted twice yields size 1")
    void hashSet_deduplicatesByExternalId() {
        Set<PublicEntity> set = new HashSet<>();
        set.add(new PublicEntity("post-7", "Institution v1", null, null));
        set.add(new PublicEntity("post-7", "Institution v2", null, null));

        // Without correct equals/hashCode this would be 2 — the classic duplicate bug.
        assertThat(set).hasSize(1);
    }

    @Test
    @DisplayName("HashSet holds distinct institutions with different externalIds")
    void hashSet_keepsDistinctInstitutions() {
        Set<PublicEntity> set = new HashSet<>();
        for (int i = 1; i <= 5; i++) {
            set.add(new PublicEntity("post-" + i, "Institution " + i, null, null));
        }
        assertThat(set).hasSize(5);
    }

    @Test
    @DisplayName("externalId must not be null — constructor enforces it")
    void nullExternalId_throwsNullPointerException() {
        assertThatThrownBy(() -> new PublicEntity(null, "Name", null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("externalId");
    }

    @Test
    @DisplayName("Comments list is defensive-copied — external mutation does not affect entity")
    void addComment_doesNotLeakInternalList() {
        PublicEntity entity = new PublicEntity("post-1", "Test", null, null);
        var comment = new Comment(1L, "post-1", "Good hospital", "Alice", null);
        entity.addComment(comment);

        var returned = entity.getComments();
        assertThat(returned).hasSize(1);

        // Attempt to mutate the returned list — should not affect internal state
        assertThatThrownBy(() -> returned.add(new Comment(2L, "post-1", "Another", "Bob", null)))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
