package com.salk.aris_backend.datamanagement.internal.entity.antiinfectives;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.envers.Audited;

import java.util.HashSet;
import java.util.Set;

@Audited
@Entity
@Table(
        name = "routes",
        schema = "data_management",
        uniqueConstraints = @UniqueConstraint(columnNames = "name")
)
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private Set<UnitDoseRouteLink> unitDoseLinks = new HashSet<>();

    // ---------------- Getters / Setters ----------------
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Set<UnitDoseRouteLink> getUnitDoseLinks() { return unitDoseLinks; }
    public void setUnitDoseLinks(Set<UnitDoseRouteLink> unitDoseLinks) { this.unitDoseLinks = unitDoseLinks; }
}

