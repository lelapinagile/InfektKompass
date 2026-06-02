package com.salk.aris_backend.datamanagement.internal.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.AntiInfective;
import jakarta.persistence.*;
import jakarta.validation.constraints.Size;
import org.hibernate.envers.Audited;

/**
 * Represents a specific dosage of a medication assigned to a treatment.
 * This entity links the generic 'AntiInfective' definition to a concrete 'Treatment' case.
 */
@Audited
@Entity
@Table(name = "med_dose", schema = "data_management")
public class MedDose {

    // -------------------- PRIMARY KEY --------------------
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    // -------------------- ATTRIBUTES --------------------
    @Column(name = "dose")
    @Size(max = 255)
    private String dose;

    @Column(name = "rank")
    private Integer rank;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    // -------------------- RELATIONSHIPS --------------------

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anti_infective_id")
    @JsonBackReference("antiInfective-medDoses")
    private AntiInfective antiInfective;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "treatment_id")
    @JsonBackReference("treatment-medDoses")
    private Treatment treatment;

    // -------------------- GETTERS / SETTERS --------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDose() {
        return dose;
    }

    public void setDose(String dose) {
        this.dose = dose;
    }

    public Integer getRank() {
        return rank;
    }

    public void setRank(Integer rank) {
        this.rank = rank;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public AntiInfective getAntiInfective() {
        return antiInfective;
    }

    public void setAntiInfective(AntiInfective antiInfective) {
        this.antiInfective = antiInfective;
    }

    public Treatment getTreatment() {
        return treatment;
    }

    public void setTreatment(Treatment treatment) {
        this.treatment = treatment;
    }
}



