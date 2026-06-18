package com.cco.ontology.persistence.postgres;

import jakarta.persistence.*;

@Entity
@Table(name = "reefer_containers")
public class ContainerEntity {

    @Id
    private String containerId;

    @Column(nullable = false)
    private String isoCode;

    protected ContainerEntity() {}

    public ContainerEntity(String containerId, String isoCode) {
        this.containerId = containerId;
        this.isoCode = isoCode;
    }

    public String getContainerId() { return containerId; }
    public String getIsoCode() { return isoCode; }
}
