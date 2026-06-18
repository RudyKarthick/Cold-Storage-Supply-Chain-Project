package com.cco.ontology.persistence.postgres;

import com.cco.ontology.domain.model.CommodityClass;
import com.cco.ontology.domain.model.ThermalProfile;
import com.cco.ontology.domain.port.ThermalProfileStorePort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PostgresThermalProfileStore implements ThermalProfileStorePort {

    private final ThermalProfileRepository repository;

    public PostgresThermalProfileStore(ThermalProfileRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<ThermalProfile> findByCommodityClass(CommodityClass commodityClass) {
        return repository.findById(commodityClass.name())
                .map(this::toDomain);
    }

    @Override
    public List<ThermalProfile> findAll() {
        return repository.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public void save(ThermalProfile profile) {
        repository.save(new ThermalProfileEntity(
                profile.commodityClass().name(),
                profile.idealTempCelsius(),
                profile.minTempCelsius(),
                profile.maxTempCelsius(),
                profile.baselineShelfLifeHours()
        ));
    }

    private ThermalProfile toDomain(ThermalProfileEntity e) {
        return new ThermalProfile(
                CommodityClass.valueOf(e.getCommodityClass()),
                e.getIdealTempCelsius(),
                e.getMinTempCelsius(),
                e.getMaxTempCelsius(),
                e.getBaselineShelfLifeHours()
        );
    }
}
