package com.salk.aris_backend.usermanagement.internal.entity;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.salk.aris_backend.datamanagement.internal.entity.EventType;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.envers.Audited;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Audited
@Entity
@Table(name = "departments",schema = "user_management")
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "name",nullable = false,length = 100)
    @NotNull
    @Size(max = 100)
    private String name;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @OneToMany(mappedBy = "department", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    @org.hibernate.envers.NotAudited
    private List<UserDepartment> memberships;

    // Hierarchical parent-child relationship
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "superdivision_id")
    @JsonBackReference(value = "dept-parent")
    private Department parentDepartment;

    @OneToMany(mappedBy = "parentDepartment", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference(value = "dept-parent")
    @org.hibernate.envers.NotAudited
    private Set<Department> childDepartments = new HashSet<>();

    // ...
    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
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

    public List<UserDepartment> getMemberships() {
        return memberships;
    }

    public void setMemberships(List<UserDepartment> memberships) {
        this.memberships = memberships;
    }
    public Department getParentDepartment() {
        return parentDepartment;
    }

    public void setParentDepartment(Department parentDepartment) {
        this.parentDepartment = parentDepartment;
    }

    public Set<Department> getChildDepartments() {
        return childDepartments;
    }

    public void setChildDepartments(Set<Department> childDepartments) {
        this.childDepartments = childDepartments;
    }

}




