package com.salk.aris_backend.datamanagement.internal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.util.HashSet;
import java.util.Set;


@Audited
@Entity
@Table(name = "treatment", schema = "data_management")
public class Treatment {

    // -------------------- PRIMARY KEY --------------------
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    // -------------------- BASIC ATTRIBUTES --------------------
    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @Column(name = "rank", nullable = false)
    @NotNull
    private int rank;

    // -------------------- RELATIONSHIPS --------------------

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "type_id", nullable = false)
    @JsonIgnore
    private Type type;

    // Cascade deletion and orphan removal for auto cleanup
    @OneToMany(mappedBy = "treatment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("rank ASC")
    private Set<MedDose> medDoses = new HashSet<>();

    // -------------------- HELPER METHODS --------------------

    public void addMedDose(MedDose medDose) {
        medDoses.add(medDose);
        medDose.setTreatment(this);
    }

    public void removeMedDose(MedDose medDose) {
        medDoses.remove(medDose);
        medDose.setTreatment(null);
    }

    // -------------------- GETTERS / SETTERS --------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public Set<MedDose> getMedDoses() {
        return medDoses;
    }

    public void setMedDoses(Set<MedDose> medDoses) {
        this.medDoses = medDoses;
    }
}

