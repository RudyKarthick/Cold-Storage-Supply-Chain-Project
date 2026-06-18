package com.cco.ontology.persistence.postgres;

import jakarta.persistence.*;

@Entity
@Table(name = "carriers")
public class CarrierEntity {

    @Id
    private String carrierId;

    @Column(nullable = false)
    private String name;

    private String scacCode;

    protected CarrierEntity() {}

    public CarrierEntity(String carrierId, String name, String scacCode) {
        this.carrierId = carrierId;
        this.name = name;
        this.scacCode = scacCode;
    }

    public String getCarrierId() { return carrierId; }
    public String getName() { return name; }
    public String getScacCode() { return scacCode; }
}
