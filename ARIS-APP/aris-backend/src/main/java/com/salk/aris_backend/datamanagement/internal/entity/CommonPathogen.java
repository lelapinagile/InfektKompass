package com.salk.aris_backend.datamanagement.internal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.envers.Audited;

import java.util.HashSet;
import java.util.Set;

@Audited
@Entity
@Table(name = "common_pathogens", schema = "data_management")
public class CommonPathogen {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name", nullable = false, length = 70)
    @NotNull
    @Size(max = 70)
    private String name;

    @OneToMany(mappedBy = "commonPathogen", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private Set<TypeCommonPathogenLink> typeLinks = new HashSet<>();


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

    public Set<TypeCommonPathogenLink> getTypeLinks() {
        return typeLinks;
    }

    public void setTypeLinks(Set<TypeCommonPathogenLink> typeLinks) {
        this.typeLinks = typeLinks;
    }
}

