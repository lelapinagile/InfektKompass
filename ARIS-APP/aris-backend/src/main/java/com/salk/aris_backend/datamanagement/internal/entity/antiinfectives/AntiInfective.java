package com.salk.aris_backend.datamanagement.internal.entity.antiinfectives;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.util.HashSet;
import java.util.Set;

@Audited
@Entity
@Table(name = "anti_infectives", schema = "data_management")
public class AntiInfective {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "active_ingredient", columnDefinition = "TEXT")
    @NotBlank
    @Size(max = 250)
    private String activeIngredient;

    @OneToMany(mappedBy = "antiInfective", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private Set<UnitDose> unitDoses = new HashSet<>();

    // ---------------- Getters / Setters ----------------
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getActiveIngredient() { return activeIngredient; }
    public void setActiveIngredient(String activeIngredient) { this.activeIngredient = activeIngredient; }

    public Set<UnitDose> getUnitDoses() { return unitDoses; }
    public void setUnitDoses(Set<UnitDose> unitDoses) { this.unitDoses = unitDoses; }
}

