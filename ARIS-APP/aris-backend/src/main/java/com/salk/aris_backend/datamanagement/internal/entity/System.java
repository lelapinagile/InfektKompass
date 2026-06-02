package com.salk.aris_backend.datamanagement.internal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonView;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.envers.Audited;

import java.util.HashSet;
import java.util.Set;
@Audited
@Entity
@Table(name = "system", schema = "data_management")
public class System {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name", nullable = false, length = 50)
    @NotNull
    @Size(max = 50)
    private String name;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @OneToMany(mappedBy = "system", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private Set<TypeSystemLink> typeLinks = new HashSet<>();

    // -------------------- GETTERS / SETTERS --------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Set<TypeSystemLink> getTypeLinks() {
        return typeLinks;
    }

    public void setTypeLinks(Set<TypeSystemLink> typeLinks) {
        this.typeLinks = typeLinks;
    }
}

