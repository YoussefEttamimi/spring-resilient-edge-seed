package com.community.aggregator.domain.port.in;

import com.community.aggregator.domain.model.PublicEntity;

public interface ManageFavoritesUseCase {

    PublicEntity toggleFavorite(String externalId);
}
