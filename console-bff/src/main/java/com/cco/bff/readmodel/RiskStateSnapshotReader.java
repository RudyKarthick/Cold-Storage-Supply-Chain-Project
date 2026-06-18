package com.cco.bff.readmodel;

import java.util.List;
import java.util.Optional;

public interface RiskStateSnapshotReader {

    List<FleetReadModel> all();

    Optional<FleetReadModel> find(String containerId);
}
