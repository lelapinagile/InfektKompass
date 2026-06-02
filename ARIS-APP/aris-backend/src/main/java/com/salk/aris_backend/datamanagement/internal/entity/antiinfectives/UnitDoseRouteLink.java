package com.salk.aris_backend.datamanagement.internal.entity.antiinfectives;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

@Audited
@Entity
@Table(name = "unit_doses_routes", schema = "data_management")
public class UnitDoseRouteLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unit_dose_id", nullable = false)
    @JsonIgnoreProperties("routeLinks")
    private UnitDose unitDose;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "route_id", nullable = false)
    @JsonIgnoreProperties("unitDoseLinks")
    private Route route;

    public UnitDoseRouteLink() {}

    public UnitDoseRouteLink(UnitDose unitDose, Route route) {
        this.unitDose = unitDose;
        this.route = route;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public UnitDose getUnitDoses() { return unitDose; }
    public void setUnitDoses(UnitDose unitDose) { this.unitDose = unitDose; }
    public Route getRoute() { return route; }
    public void setRoute(Route route) { this.route = route; }
}

