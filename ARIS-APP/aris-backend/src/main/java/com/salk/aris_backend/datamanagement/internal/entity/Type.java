package com.salk.aris_backend.datamanagement.internal.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonView;
import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Audited
@Entity
@Table(name = "type", schema = "data_management")
public class Type {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name", nullable = false)
    @NotNull
    private String name;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @Column(name = "diagnosis", columnDefinition = "TEXT")
    private String diagnosis;

    @Column(name = "duration")
    @Nullable
    private String duration;

    // -------------------- RELATIONSHIPS --------------------

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "superdivision_id")
    @JsonBackReference(value = "type-parent")
    private Type parentType;

    @OneToMany(mappedBy = "parentType", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference(value = "type-parent")
    private Set<Type> childTypes = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_type_id", nullable = false)
    @NotNull(message = "EventType is mandatory")
    @JsonBackReference
    @JsonIgnore
    private EventType eventType;

    @OneToMany(mappedBy = "type", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private Set<TypeSystemLink> systemLinks = new HashSet<>();

    @OneToMany(mappedBy = "type", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private Set<Treatment> treatments = new HashSet<>();

    @OneToMany(mappedBy = "type", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private Set<TypeCommonPathogenLink> pathogenLinks = new HashSet<>();

    // -------------------- GETTERS / SETTERS --------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }
    public Type getParentType() { return parentType; }
    public void setParentType(Type parentType) { this.parentType = parentType; }
    public Set<Type> getChildTypes() { return childTypes; }
    public void setChildTypes(Set<Type> childTypes) { this.childTypes = childTypes; }
    public EventType getEventType() { return eventType; }
    public void setEventType(EventType eventType) { this.eventType = eventType; }
    public Set<Treatment> getTreatments() { return treatments; }
    public void setTreatments(Set<Treatment> treatments) { this.treatments = treatments; }

    public Set<TypeCommonPathogenLink> getPathogenLinks() {
        return pathogenLinks;
    }

    public void setPathogenLinks(Set<TypeCommonPathogenLink> pathogenLinks) {
        this.pathogenLinks = pathogenLinks;
    }

    public Set<TypeSystemLink> getSystemLinks() {
        return systemLinks;
    }

    public void setSystemLinks(Set<TypeSystemLink> systemLinks) {
        this.systemLinks = systemLinks;
    }

    // -------------------- JSON OUTPUT HELPERS --------------------

    /**
     * Calculates the total number of MedDoses across all Treatments in this Type.
     */
    public int getTotalMedDosesCount() {
        return treatments.stream()
                .mapToInt(treatment -> {
                    if (treatment.getMedDoses() != null && !treatment.getMedDoses().isEmpty()) {
                        return treatment.getMedDoses().size();
                    }
                    return 1; // Fallback row for treatments without med doses
                })
                .sum();
    }


}

