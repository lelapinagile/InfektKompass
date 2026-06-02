package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.RouteCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.RoutePageRequest;
import com.salk.aris_backend.datamanagement.api.response.RouteResponse;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.Route;
import com.salk.aris_backend.datamanagement.internal.mapper.RouteMapper;
import com.salk.aris_backend.datamanagement.internal.repository.RouteRepository;
import com.salk.aris_backend.datamanagement.internal.specification.RouteSpecification;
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
public class RouteService {

    private final RouteRepository routeRepository;
    private final RouteMapper mapper;

    public RouteService(
            RouteRepository systemRepository,
            RouteMapper mapper
    ) {
        this.routeRepository = systemRepository;
        this.mapper = mapper;
    }

    public Route createRoute(Route route) {
        return routeRepository.save(route);
    }

    public RouteResponse createRouteFromDTO(RouteCreateRequest request) {
        return mapper.toResponse(routeRepository.findByNameIgnoreCase(request.getName())
                .orElseGet(() -> {
                    Route newRoute = new Route();
                    newRoute.setName(request.getName());
                    return routeRepository.save(newRoute);
                }));
    }

    public RouteResponse updateRoute(Long id, RouteCreateRequest request) {
        Route existing = findById(id);
        existing.setName(request.getName());
        return mapper.toResponse(routeRepository.save(existing));
    }

    public Route findById(Long id) {
        return routeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Route not found!"));
    }

    public void deleteRoute(Long id) {
        if (!routeRepository.existsById(id)) {
            throw new EntityNotFoundException("Route not found with id: " + id);
        }
        routeRepository.deleteById(id);
    }

    public RouteResponse getRouteById(Long id) {
        return mapper.toResponse(routeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Route not found with id: " + id)));
    }

    public Page<Route> createPage(RoutePageRequest request) {
        // Default sort by "name"
        Pageable pageable = PaginationUtils.createPageable(request, "name");
        List<Specification<Route>> specs = new ArrayList<>();

        if (request.getName() != null) {
            specs.add(RouteSpecification.nameContains(request.getName()));
        }

        Specification<Route> spec = PaginationUtils.combineSpecifications(specs, request);
        return routeRepository.findAll(spec, pageable);
    }

    public List<RouteResponse> getPagedList(RoutePageRequest request) {
        return createPage(request).getContent().stream().map(mapper::toResponse).toList();
    }

    public Page<RouteResponse> getPage(RoutePageRequest request) {
        return createPage(request).map(mapper::toResponse);
    }

    public int getPageCount(RoutePageRequest request) {
        return createPage(request).getTotalPages();
    }

    public List<RouteResponse> getAllRoutes() {
        return routeRepository.findAll().stream().map(mapper::toResponse).toList();
    }

}





