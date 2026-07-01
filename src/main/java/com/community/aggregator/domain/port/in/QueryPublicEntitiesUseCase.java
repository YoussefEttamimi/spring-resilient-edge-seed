package com.community.aggregator.domain.port.in;

import com.community.aggregator.domain.model.InstitutionSummary;
import com.community.aggregator.domain.model.PublicEntity;

import java.util.List;

public interface QueryPublicEntitiesUseCase {

    List<InstitutionSummary> listAll();

    PublicEntity getByExternalId(String externalId);
}
