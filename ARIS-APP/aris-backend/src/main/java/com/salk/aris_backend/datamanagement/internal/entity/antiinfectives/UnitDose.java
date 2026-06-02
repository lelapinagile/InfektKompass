package com.salk.aris_backend.datamanagement.internal.entity.antiinfectives;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Audited
@Entity
@Table(name = "unit_doses", schema = "data_management")
public class UnitDose {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name", columnDefinition = "TEXT")
    private String name;

    @Column(name = "dose_adults", columnDefinition = "TEXT")
    private String adultDose;

    @Column(name = "high_dose", columnDefinition = "TEXT")
    private String highDose;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @ManyToOne
    @JoinColumn(name = "anti_infective_id")
    @JsonIgnore
    private AntiInfective antiInfective;

    @OneToMany(mappedBy = "unitDose", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private Set<UnitDoseRouteLink> routeLinks = new HashSet<>();

    @ManyToOne
    @JoinColumn(name = "category_restrictor_id")
    private CategoryRestrictor categoryRestrictor;

    // ---------------- JSON Customization ----------------
    public Set<Route> getRoutes() {
        return routeLinks.stream()
                .map(UnitDoseRouteLink::getRoute)
                .collect(Collectors.toSet());
    }

    // ---------------- Helper Methods ----------------
    public void addRoute(Route route) {
        boolean exists = routeLinks.stream()
                .anyMatch(link -> link.getRoute().equals(route));
        if (!exists) {
            UnitDoseRouteLink link = new UnitDoseRouteLink(this, route);
            routeLinks.add(link);
        }
    }

    // ---------------- Getters / Setters ----------------
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAdultDose() { return adultDose; }
    public void setAdultDose(String adultDose) { this.adultDose = adultDose; }

    public String getHighDose() { return highDose; }
    public void setHighDose(String highDose) { this.highDose = highDose; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Set<UnitDoseRouteLink> getRouteLinks() { return routeLinks; }
    public void setRouteLinks(Set<UnitDoseRouteLink> routeLinks) { this.routeLinks = routeLinks; }

    public AntiInfective getAntiInfective() { return antiInfective; }
    public void setAntiInfective(AntiInfective antiInfective) { this.antiInfective = antiInfective; }

    public CategoryRestrictor getCategoryRestrictor() { return categoryRestrictor; }
    public void setCategoryRestrictor(CategoryRestrictor categoryRestrictor) { this.categoryRestrictor = categoryRestrictor; }
}

