package com.salk.aris_backend.datamanagement.internal.dto.CreateRequest;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public class TreatmentCreateRequest {

    private Long id;

    @Size(max = 5000, message = "Comment must not exceed 5000 characters")
    private String comment;

    @Min(value = 0, message = "Rank must be 0 or greater")
    private int rank;

    private Long typeId;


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

    public Long getTypeId() {
        return typeId;
    }

    public void setTypeId(Long typeId) {
        this.typeId = typeId;
    }
}