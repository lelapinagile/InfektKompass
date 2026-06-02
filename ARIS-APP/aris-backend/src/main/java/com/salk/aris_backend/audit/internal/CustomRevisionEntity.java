package com.salk.aris_backend.audit.internal;

import org.hibernate.envers.ModifiedEntityNames;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@RevisionEntity(CustomRevisionListener.class)
@Table(name = "REVINFO", schema = "audit")
public class CustomRevisionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "rev_seq")
    @SequenceGenerator(
            name = "rev_seq",
            sequenceName = "audit.revinfo_seq",
            allocationSize = 1
    )
    @RevisionNumber
    private int id;

    @RevisionTimestamp
    @Column(name = "REVTSTMP", columnDefinition = "TIMESTAMP")
    private LocalDateTime timestamp;

    private String modifierUser;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "REVCHANGES", schema = "audit", joinColumns = @JoinColumn(name = "REV"))
    @Column(name = "ENTITYNAME")
    @ModifiedEntityNames
    private Set<String> modifiedEntityNames = new HashSet<>();

    public int getId() {
        return id;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getModifierUser() {
        return modifierUser;
    }

    public void setModifierUser(String modifierUser) {
        this.modifierUser = modifierUser;
    }

    public Set<String> getModifiedEntityNames() {
        return modifiedEntityNames;
    }

    public void setModifiedEntityNames(Set<String> modifiedEntityNames) {
        this.modifiedEntityNames = modifiedEntityNames;
    }
}