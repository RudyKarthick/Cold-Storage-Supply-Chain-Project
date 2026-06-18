package com.cco.ontology.persistence.postgres;

import jakarta.persistence.*;

@Entity
@Table(name = "perishable_batches")
public class BatchEntity {

    @Id
    private String batchId;

    @Column(nullable = false)
    private String commodityClass;

    private String lotId;
    private String customsDeclarationId;

    protected BatchEntity() {}

    public BatchEntity(String batchId, String commodityClass, String lotId, String customsDeclarationId) {
        this.batchId = batchId;
        this.commodityClass = commodityClass;
        this.lotId = lotId;
        this.customsDeclarationId = customsDeclarationId;
    }

    public String getBatchId() { return batchId; }
    public String getCommodityClass() { return commodityClass; }
    public String getLotId() { return lotId; }
    public String getCustomsDeclarationId() { return customsDeclarationId; }
}
