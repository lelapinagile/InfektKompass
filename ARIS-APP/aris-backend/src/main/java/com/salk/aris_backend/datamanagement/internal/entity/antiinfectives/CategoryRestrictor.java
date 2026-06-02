package com.salk.aris_backend.datamanagement.internal.entity.antiinfectives;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.envers.Audited;

import java.util.Set;

@Audited
@Entity
@Table(name = "category_restrictors", schema = "data_management")
public class CategoryRestrictor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name", columnDefinition = "TEXT")
    private String name;

    @Column(name = "color", nullable = false, length = 25)
    @NotNull
    @Size(max = 25)
    private String color;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    // Optional: bidirectional link from CategoryRestrictor → AntiInfective
    @OneToMany(mappedBy = "categoryRestrictor", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JsonIgnore
    private Set<UnitDose> unitDoses;

    // ---------------- Getters / Setters ----------------
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Set<UnitDose> getUnitDoses() { return unitDoses; }
    public void setUnitDoses(Set<UnitDose> unitDoses) { this.unitDoses = unitDoses; }
}


