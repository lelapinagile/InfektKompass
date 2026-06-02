package com.salk.aris_backend.datamanagement.internal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.envers.Audited;

import java.util.List;

@Audited
@Entity
@Table(name = "Event_type", schema = "data_management")
public class EventType {
    @Id
    @Column(name = "id")
    private Long id;


    @Column(name = "name",nullable = false,length = 50)
    @NotNull
    @Size(max = 50)
    private String name;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @OneToMany(mappedBy = "eventType", cascade = CascadeType.ALL)
    @JsonIgnore
    private List<Type> types;


    //Region SetterGetter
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

    public List<Type> getTypes() {
        return types;
    }

    public void setTypes(List<Type> types) {
        this.types = types;
    }
    //EndRegion
}


