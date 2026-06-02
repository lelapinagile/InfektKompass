package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.EventTypeCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.EventTypePageRequest;
import com.salk.aris_backend.datamanagement.api.response.EventTypeResponse;
import com.salk.aris_backend.datamanagement.internal.entity.EventType;
import com.salk.aris_backend.datamanagement.internal.mapper.EventTypeMapper;
import com.salk.aris_backend.datamanagement.internal.repository.EventtypeRepository;
import com.salk.aris_backend.datamanagement.internal.specification.EventTypeSpecification;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class EventTypeService {

    private final EventtypeRepository eventtypeRepository;
    private final EventTypeMapper mapper;

    public EventTypeService(
            EventtypeRepository eventtypeRepository,
            EventTypeMapper mapper
    ) {
        this.eventtypeRepository = eventtypeRepository;
        this.mapper = mapper;

    }

    public EventType create(EventType type) {
        return eventtypeRepository.save(type);
    }

    public EventType createFromDTO(EventTypeCreateRequest createRequest) {
        EventType eventType = new EventType();
        eventType.setName(createRequest.name());
        eventType.setComment(createRequest.comment());

        return eventtypeRepository.save(eventType);
    }

    public EventType update(Long id, EventType details) {
        EventType existing = eventtypeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("EventType not found"));
        existing.setName(details.getName());
        existing.setComment(details.getComment());
        return eventtypeRepository.save(existing);
    }

    public List<EventTypeResponse> getAll() {
        return eventtypeRepository.findAll().stream().map(mapper::toResponse).toList();
    }


    public Page<EventType> createPage(EventTypePageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "name");
        List<Specification<EventType>> specs = new ArrayList<>(2);

        if (request.getName() != null && !request.getName().isBlank()) {
            specs.add(EventTypeSpecification.nameContains(request.getName()));
        }
        if (request.getComment() != null && !request.getComment().isBlank()) {
            specs.add(EventTypeSpecification.commentContains(request.getComment()));
        }

        Specification<EventType> spec = PaginationUtils.combineSpecifications(specs, request);
        return eventtypeRepository.findAll(spec, pageable);
    }

    public List<EventTypeResponse> getPagedList(EventTypePageRequest request) {
        return createPage(request).getContent().stream().map(mapper::toResponse).toList();
    }
    public Page<EventTypeResponse> getPage(EventTypePageRequest request) {
        return createPage(request).map(mapper::toResponse);
    }

    public int getPageCount(EventTypePageRequest request) {
        return createPage(request).getTotalPages();
    }

    public void delete(Long id) {
        eventtypeRepository.deleteById(id);
    }


    public EventType findById(Long id) {
        return eventtypeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("EventType not found with id: " + id));
    }

    public EventTypeResponse getById(Long id) {
        return mapper.toResponse(findById(id));
    }
}




