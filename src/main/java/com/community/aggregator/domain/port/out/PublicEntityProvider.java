package com.community.aggregator.domain.port.out;

import com.community.aggregator.domain.model.PublicEntity;

import java.util.List;
import java.util.Optional;

/**
 * Output port: abstracts the external public-data API.
 * The infrastructure adapter (PublicDataApiClient) implements this.
 */
public interface PublicEntityProvider {

    List<PublicEntity> fetchAll();

    Optional<PublicEntity> fetchById(String externalId);

    boolean isDegraded();
}
