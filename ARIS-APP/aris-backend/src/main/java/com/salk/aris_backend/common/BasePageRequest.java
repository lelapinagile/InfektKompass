package com.salk.aris_backend.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.List;

public abstract class BasePageRequest {
    @Min(0)
    private int page = 0;

    @Min(1)
    @Max(200)
    private int size = 10;

    private boolean ascending = true;

    @Size(max = 100)
    private String sortBy;

    private boolean useOrLogic = false;
    private List<Long> ids;

    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }
    public int getSize() { return size; }
    public void setSize(int size) { this.size = size; }
    public boolean isAscending() { return ascending; }
    public void setAscending(boolean ascending) { this.ascending = ascending; }
    public String getSortBy() { return sortBy; }
    public void setSortBy(String sortBy) { this.sortBy = sortBy; }
    public boolean isUseOrLogic() { return useOrLogic; }
    public void setUseOrLogic(boolean useOrLogic) { this.useOrLogic = useOrLogic; }
    public List<Long> getIds() { return ids; }
    public void setIds(List<Long> ids) { this.ids = ids; }
}