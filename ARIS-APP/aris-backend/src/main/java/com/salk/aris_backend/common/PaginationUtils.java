package com.salk.aris_backend.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

public class PaginationUtils {

    public static Pageable createPageable(BasePageRequest request, String defaultSortField) {
        String sortBy = (request.getSortBy() == null || request.getSortBy().isBlank())
                ? defaultSortField
                : request.getSortBy();

        Sort sort = Sort.by(request.isAscending() ? Sort.Direction.ASC : Sort.Direction.DESC, sortBy);

        // Clamp page and size to safe bounds
        int page = Math.max(0, request.getPage());
        int size = Math.min(Math.max(1, request.getSize()), 200);

        return PageRequest.of(page, size, sort);
    }

    /**
     * Combines specifications using AND or OR logic based on request config.
     * If the request contains a non-empty ids list, it is always AND-ed as a hard constraint
     * on top of the filter logic, regardless of useOrLogic.
     */
    public static <T> Specification<T> combineSpecifications(List<Specification<T>> specs, BasePageRequest request) {
        Specification<T> filterSpec;

        if (specs.isEmpty()) {
            filterSpec = Specification.allOf();
        } else {
            filterSpec = request.isUseOrLogic() ? Specification.anyOf() : Specification.allOf();
            for (Specification<T> spec : specs) {
                if (request.isUseOrLogic()) {
                    filterSpec = filterSpec.or(spec);
                } else {
                    filterSpec = filterSpec.and(spec);
                }
            }
        }

        if (request.getIds() != null && !request.getIds().isEmpty()) {
            Specification<T> idSpec = (root, query, cb) -> root.get("id").in(request.getIds());
            return filterSpec.and(idSpec);
        }

        return filterSpec;
    }
}