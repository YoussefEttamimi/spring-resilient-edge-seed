package com.community.aggregator.application;

import com.community.aggregator.domain.exception.EntityNotFoundException;
import com.community.aggregator.domain.model.InstitutionSummary;
import com.community.aggregator.domain.model.PublicEntity;
import com.community.aggregator.domain.port.out.InstitutionRepositoryPort;
import com.community.aggregator.domain.port.out.PublicEntityProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Unit tests for QueryPublicEntitiesService.
 *
 * Constructor injection makes this trivial: no Spring context, no mocking framework
 * setup beyond Mockito. This is the main testability benefit of DI-by-constructor.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("QueryPublicEntitiesService — unit tests")
class QueryPublicEntitiesServiceTest {

    @Mock
    private PublicEntityProvider publicEntityProvider;

    @Mock
    private InstitutionRepositoryPort institutionRepository;

    private QueryPublicEntitiesService service;

    @BeforeEach
    void setUp() {
        service = new QueryPublicEntitiesService(publicEntityProvider, institutionRepository);
    }

    @Test
    @DisplayName("listAll merges API data with local favorite in ONE local query")
    void listAll_mergesFavoriteFromLocalDb() {
        // API returns 3 institutions
        List<PublicEntity> apiEntities = List.of(
                new PublicEntity("post-1", "Hospital A", "Desc", "group-1"),
                new PublicEntity("post-2", "School B", "Desc", "group-1"),
                new PublicEntity("post-3", "Center C", "Desc", "group-2")
        );
        when(publicEntityProvider.fetchAll()).thenReturn(apiEntities);

        // Only post-1 is marked as favorite in local DB
        when(institutionRepository.findAllSummaries()).thenReturn(List.of(
                new InstitutionSummary("post-1", "Hospital A", "group-1", true)
        ));

        List<InstitutionSummary> result = service.listAll();

        assertThat(result).hasSize(3);
        assertThat(result.stream().filter(s -> s.externalId().equals("post-1")).findFirst())
                .map(InstitutionSummary::favorite).hasValue(true);
        assertThat(result.stream().filter(s -> s.externalId().equals("post-2")).findFirst())
                .map(InstitutionSummary::favorite).hasValue(false);

        // Verify: only ONE call to the local DB (not N calls for N institutions)
        verify(institutionRepository, times(1)).findAllSummaries();
        verify(institutionRepository, never()).findByExternalId(any());
    }

    @Test
    @DisplayName("getByExternalId merges API entity with local comments")
    void getByExternalId_mergesLocalComments() {
        PublicEntity apiEntity = new PublicEntity("post-1", "Hospital A", "Desc", "group-1");
        when(publicEntityProvider.fetchById("post-1")).thenReturn(Optional.of(apiEntity));

        PublicEntity localWithComments = new PublicEntity("post-1", "Hospital A", "Desc", "group-1");
        localWithComments.setFavorite(true);
        when(institutionRepository.findByExternalIdWithComments("post-1"))
                .thenReturn(Optional.of(localWithComments));

        PublicEntity result = service.getByExternalId("post-1");

        assertThat(result.isFavorite()).isTrue();
        verify(institutionRepository).findByExternalIdWithComments("post-1");
    }

    @Test
    @DisplayName("getByExternalId throws EntityNotFoundException when API returns empty")
    void getByExternalId_notFoundInApi_throwsException() {
        when(publicEntityProvider.fetchById("post-999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByExternalId("post-999"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("post-999");
    }
}
