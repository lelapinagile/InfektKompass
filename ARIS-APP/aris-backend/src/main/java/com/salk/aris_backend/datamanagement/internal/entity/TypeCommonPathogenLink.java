package com.salk.aris_backend.datamanagement.internal.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;

@Audited
@Entity
@Table(name = "type_common_pathogen", schema = "data_management")
public class TypeCommonPathogenLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "type_id", nullable = false)
    private Type type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "common_pathogen_id", nullable = false)
    private CommonPathogen commonPathogen;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public CommonPathogen getCommonPathogen() {
        return commonPathogen;
    }

    public void setCommonPathogen(CommonPathogen commonPathogen) {
        this.commonPathogen = commonPathogen;
    }
}

