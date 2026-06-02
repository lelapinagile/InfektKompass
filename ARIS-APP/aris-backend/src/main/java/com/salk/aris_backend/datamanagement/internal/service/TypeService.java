package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.CommonPathogenCreateRequest;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.TreatmentFullCreateRequest;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.TypeCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.TypePageRequest;
import com.salk.aris_backend.datamanagement.api.response.TypeResponse;
import com.salk.aris_backend.datamanagement.api.response.TypeTreeResponse;
import com.salk.aris_backend.datamanagement.internal.entity.*;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.*;
import com.salk.aris_backend.datamanagement.internal.entity.System;
import com.salk.aris_backend.datamanagement.internal.mapper.TypeMapper;
import com.salk.aris_backend.datamanagement.internal.repository.*;
import com.salk.aris_backend.datamanagement.internal.specification.TypeSpecification;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class TypeService {

    private final TypeRepository typeRepository;
    private final EventTypeService eventTypeService;
    private final SystemService systemService;
    private final CommonPathogenService commonPathogenService;
    private final TypeCommonPathogensLinkService commonPathogensLinkService;
    private final TreatmentService treatmentService;
    private final TypeMapper mapper;

    public TypeService(TypeRepository typeRepository,
                       EventTypeService eventTypeService,
                       SystemService systemService,
                       CommonPathogenService commonPathogenService,
                       TypeCommonPathogensLinkService commonPathogensLinkService,
                       @Lazy TreatmentService treatmentService,
                       TypeMapper mapper) {
        this.typeRepository = typeRepository;
        this.eventTypeService = eventTypeService;
        this.systemService = systemService;
        this.commonPathogenService = commonPathogenService;
        this.commonPathogensLinkService = commonPathogensLinkService;
        this.treatmentService = treatmentService;
        this.mapper = mapper;
    }

    // ---------------- CREATE ----------------

    @Transactional
    public Type mapFromDTO(TypeCreateRequest request){
        Type type = new Type();
        type.setName(request.getName());
        type.setComment(request.getComment());
        type.setDuration(request.getDuration());
        type.setDiagnosis(request.getDiagnosis());

        // Set mandatory EventType
        EventType eventType = eventTypeService.findById(request.getEventTypeId());
        type.setEventType(eventType);

        // Set optional Parent Type (Superdivision)
        if (request.getParentTypeId() != null) {
            Type parent = typeRepository.findById(request.getParentTypeId())
                    .orElseThrow(() -> new EntityNotFoundException("Parent Type not found"));
            type.setParentType(parent);
        }

        // Initialize and Map M:N Systems via Link Entity
        if (request.getSystemIds() != null && !request.getSystemIds().isEmpty()) {
            mapSystemsToType(type, request.getSystemIds());
        }

        return type;
    }

    @Transactional
    public TypeResponse createFromDTO(TypeCreateRequest request) {
        Type type = mapFromDTO(request);
        return mapper.toResponse(typeRepository.save(type));
    }

    @Transactional
    public TypeResponse createFullType(TypeCreateRequest request) {
        Type type = mapFromDTO(request);

        // Also persist nested treatments and pathogens
        updateCommonPathogenLinks(type, request.getCommonPathogens());
        updateTreatments(type, request.getTreatments());

        return mapper.toResponse(typeRepository.save(type));
    }

    // ---------------- UPDATE ----------------

    @Transactional
    public TypeResponse updateTypeFromDTO(Long id, TypeCreateRequest request) {
        Type type = typeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Type not found with id: " + id));

        updateBasicFields(id, type, request);

        return mapper.toResponse(typeRepository.save(type));
    }

    public void updateBasicFields(Long id, Type type, TypeCreateRequest request){


        type.setName(request.getName());
        type.setComment(request.getComment());
        type.setDuration(request.getDuration());
        type.setDiagnosis(request.getDiagnosis());

        // Update EventType
        if (request.getEventTypeId() != null) {
            EventType eventType = eventTypeService.findById(request.getEventTypeId());
            type.setEventType(eventType);
        }

        // Update M:N Systems
        if (request.getSystemIds() != null) {
            type.getSystemLinks().clear();
            mapSystemsToType(type, request.getSystemIds());
        }

        // Update Parent Type
        if (request.getParentTypeId() != null) {
            verifyNoHierarchyCycle(id, request.getParentTypeId());
            Type parent = typeRepository.findById(request.getParentTypeId())
                    .orElseThrow(() -> new EntityNotFoundException("Parent Type not found"));
            type.setParentType(parent);
        } else {
            type.setParentType(null);
        }
    }

    @Transactional
    public TypeResponse updateFullType(Long id, TypeCreateRequest request) {
        Type type = typeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Type not found with id: " + id));

        // 1. Update Basic Fields
        updateBasicFields(id, type, request);

        // 2. Update Nested Collections
        updateCommonPathogenLinks(type, request.getCommonPathogens());
        updateTreatments(type, request.getTreatments());

        return mapper.toResponse(typeRepository.save(type));
    }

    // ---------------- HELPERS ----------------

    /**
     * Updates the treatments associated with a Type.
     * Delegates the deep mapping of the Treatment and its MedDoses to TreatmentService.
     */
    private void updateTreatments(Type type, List<TreatmentFullCreateRequest> treatmentRequests) {
        if (treatmentRequests == null) return;

        // 1. Map existing treatments by ID to preserve them during update
        // Assuming Treatment entity has getTreatmentId()
        Map<Long, Treatment> existingMap = type.getTreatments().stream()
                .filter(t -> t.getId() != null)
                .collect(Collectors.toMap(Treatment::getId, t -> t));

        Set<Treatment> updatedTreatments = new HashSet<>();

        for (TreatmentFullCreateRequest req : treatmentRequests) {
            Treatment treatment;

            if (req.getId() != null && existingMap.containsKey(req.getId())) {
                treatment = existingMap.get(req.getId());
            } else {
                treatment = new Treatment();
                treatment.setType(type);
            }

            treatmentService.mapFullEntity(treatment, req);
            updatedTreatments.add(treatment);
        }

        type.getTreatments().clear();
        type.getTreatments().addAll(updatedTreatments);
    }

    private void updateCommonPathogenLinks(Type type, List<CommonPathogenCreateRequest> commonPathogens) {
        Map<Long, TypeCommonPathogenLink> existingLinkMap = type.getPathogenLinks().stream()
                .collect(Collectors.toMap(
                        link -> link.getCommonPathogen().getId(),
                        link -> link,
                        (existing, replacement) -> existing
                ));

        List<TypeCommonPathogenLink> updatedLinks = new ArrayList<>();

        if (commonPathogens != null && !commonPathogens.isEmpty()) {
            for (CommonPathogenCreateRequest dto : commonPathogens) {
                CommonPathogen pathogen;

                if (dto.getId() != null) {
                    // Reuse existing pathogen, or create it with the given id if not found
                    pathogen = commonPathogenService.findByIdOptional(dto.getId())
                            .orElseGet(() -> {
                                CommonPathogen newPathogen = new CommonPathogen();
                                newPathogen.setName(dto.getName());
                                return commonPathogenService.save(newPathogen);
                            });
                } else {
                    // Create a brand-new pathogen from name
                    if (dto.getName() == null || dto.getName().isBlank()) {
                        throw new IllegalArgumentException("Pathogen name is required when no ID is provided");
                    }
                    CommonPathogen newPathogen = new CommonPathogen();
                    newPathogen.setName(dto.getName());
                    pathogen = commonPathogenService.save(newPathogen);
                }

                TypeCommonPathogenLink link;
                if (existingLinkMap.containsKey(pathogen.getId())) {
                    link = existingLinkMap.get(pathogen.getId());
                } else {
                    link = commonPathogensLinkService.createNewLink(type, pathogen);
                }

                updatedLinks.add(link);
            }
        }

        type.getPathogenLinks().clear();
        type.getPathogenLinks().addAll(updatedLinks);
    }

    private void mapSystemsToType(Type type, List<Long> systemIds) {
        for (Long sId : systemIds) {
            System system = systemService.findById(sId);
            TypeSystemLink link = new TypeSystemLink();
            link.setType(type);
            link.setSystem(system);
            type.getSystemLinks().add(link);
        }
    }

    // ---------------- DELETE ----------------

    public void deleteType(Long typeId) {
        Type type = typeRepository.findById(typeId)
                .orElseThrow(() -> new EntityNotFoundException("Type not found"));

        if (type.getParentType() != null) {
            type.getParentType().getChildTypes().remove(type);
        }
        typeRepository.delete(type);
    }

    // ---------------- SEARCH ----------------

    public Page<Type> createPage(TypePageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "name");
        List<Specification<Type>> specs = new ArrayList<>();

        if (request.getName() != null) specs.add(TypeSpecification.nameContains(request.getName()));
        if (request.getDiagnosis() != null) specs.add(TypeSpecification.diagnosisContains(request.getDiagnosis()));
        if (request.getDuration() != null) specs.add(TypeSpecification.durationContains(request.getDuration()));
        if (request.getEventTypeId() != null) specs.add(TypeSpecification.hasEventType(request.getEventTypeId()));
        if (request.getSystemId() != null) specs.add(TypeSpecification.hasSystem(request.getSystemId()));
        if (request.getSuperdivisionId() != null) specs.add(TypeSpecification.hasSuperdivision(request.getSuperdivisionId()));
        if (Boolean.TRUE.equals(request.getIsRoot())) specs.add(TypeSpecification.isRoot());

        Specification<Type> spec = PaginationUtils.combineSpecifications(specs, request);
        return typeRepository.findAll(spec, pageable);
    }

    public List<TypeResponse> getPagedList(TypePageRequest request) {
        return createPage(request).getContent().stream().map(mapper::toResponse).toList();
    }
    public Page<TypeResponse> getPage(TypePageRequest request) {
        return createPage(request).map(mapper::toResponse);
    }

    public int getPageCount(TypePageRequest request) {
        return createPage(request).getTotalPages();
    }

    private void verifyNoHierarchyCycle(Long childId, Long potentialParentId) {
        if (potentialParentId == null) return;

        if (childId.equals(potentialParentId) ||
                typeRepository.isAncestor(childId, potentialParentId)) {
            throw new IllegalArgumentException("Circular dependency detected");
        }
    }

    public TypeResponse getTypeById(Long typeId) {
        return mapper.toResponse(typeRepository.findById(typeId)
                .orElseThrow(() -> new EntityNotFoundException("Type not found: " + typeId)));
    }
    public List<Type> getAllTypes() { return typeRepository.findAll(); }
    public TypeResponse addTypeToParent(Long childId, Long parentId) {
        verifyNoHierarchyCycle(childId, parentId);
        Type child = findById(childId);
        Type parent = findById(parentId);
        child.setParentType(parent);
        return mapper.toResponse(typeRepository.save(child));
    }
    public Type removeTypeFromParent(Long childId) {
        Type child = findById(childId);
        if (child.getParentType() == null) throw new IllegalStateException("Type is already a root type.");
        child.setParentType(null);
        return typeRepository.save(child);
    }

    public List<TypeResponse> getChildren(Long typeId) {
        Type parent = findById(typeId);
        List<Type> types = new ArrayList<>();
        if (parent.getChildTypes() != null) types.addAll(parent.getChildTypes());
        return types.stream().map(mapper::toResponse).toList();
    }

    public Long getParentOfType(Long childId) {
        Type child = findById(childId);
        return (child.getParentType() != null) ? child.getParentType().getId() : null;
    }

    public Type findById(Long id) {
        return typeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Type not found with id: " + id));
    }

    public TypeTreeResponse getTree(Long id) {
        // 1. Fetch all nodes in the subtree with ONE database call
        List<Type> allNodes = typeRepository.findAllDescendants(id);

        if (allNodes.isEmpty()) {
            throw new EntityNotFoundException("Type not found with id: " + id);
        }

        // 2. Map every entity to a DTO and store in a map for quick lookup
        Map<Long, TypeTreeResponse> dtoMap = new HashMap<>();
        for (Type node : allNodes) {
            TypeTreeResponse dto = new TypeTreeResponse();
            dto.setId(node.getId());
            dto.setName(node.getName());
            dto.setChildTypes(new ArrayList<>());
            dtoMap.put(dto.getId(), dto);
        }

        // 3. Assemble the tree structure
        TypeTreeResponse root = null;
        for (Type node : allNodes) {
            TypeTreeResponse currentDto = dtoMap.get(node.getId());

            if (node.getId().equals(id)) {
                root = currentDto;
            } else if (node.getParentType() != null) {
                // Find the parent's DTO in our map and add this child to it
                TypeTreeResponse parentDto = dtoMap.get(node.getParentType().getId());
                if (parentDto != null) {
                    parentDto.getChildTypes().add(currentDto);
                }
            }
        }

        return root;
    }

    public TypeTreeResponse getRootTree(Long typeId) {
        Long rootId = typeRepository.findRootAncestorId(typeId);
        return getTree(rootId);
    }
}





