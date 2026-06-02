package com.salk.aris_backend.datamanagement.api.request;

import com.salk.aris_backend.common.BasePageRequest;

public class SystemPageRequest extends BasePageRequest {
    String name;
    String comment;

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
}

