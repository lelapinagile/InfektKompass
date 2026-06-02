package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.MedDoseCreateRequest;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.TreatmentCreateRequest;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.TreatmentFullCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.TreatmentPageRequest;
import com.salk.aris_backend.datamanagement.api.response.TreatmentResponse;
import com.salk.aris_backend.datamanagement.internal.entity.MedDose;
import com.salk.aris_backend.datamanagement.internal.entity.Treatment;
import com.salk.aris_backend.datamanagement.internal.mapper.TreatmentMapper;
import com.salk.aris_backend.datamanagement.internal.repository.TreatmentRepository;
import com.salk.aris_backend.datamanagement.internal.specification.TreatmentSpecification;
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
public class TreatmentService {

    private final TreatmentRepository treatmentRepository;
    private final TypeService typeService;
    private final AntiInfectiveService antiInfectiveService;
    private final TreatmentMapper mapper;

    public TreatmentService(TreatmentRepository treatmentRepository,
                            @Lazy TypeService typeService,
                            AntiInfectiveService antiInfectiveService,
                            TreatmentMapper mapper) {
        this.treatmentRepository = treatmentRepository;
        this.typeService = typeService;
        this.antiInfectiveService = antiInfectiveService;
        this.mapper = mapper;
    }

    // ---------------- CRUD OPERATIONS ----------------

    public TreatmentResponse createFromDTO(TreatmentCreateRequest request) {
        Treatment treatment = new Treatment();
        mapFields(treatment, request);
        return mapper.toResponse(treatmentRepository.save(treatment));
    }

    public TreatmentResponse createFull(TreatmentFullCreateRequest request) {
        Treatment treatment = new Treatment();
        mapFullEntity(treatment, request);
        return mapper.toResponse(treatmentRepository.save(treatment));
    }

    public TreatmentResponse update(Long id, TreatmentCreateRequest request) {
        Treatment existing = findById(id);
        mapFields(existing, request);
        return mapper.toResponse(treatmentRepository.save(existing));
    }

    /**
     * Maps fields and nested MedDoses from the request to the entity.
     * Public visibility allows TypeService to delegate MedDose synchronization here.
     */
    public void mapFullEntity(Treatment treatment, TreatmentFullCreateRequest request) {
        // Map basic fields
        mapFields(treatment, request);

        // Sync MedDoses (Nested Children)
        updateMedDoses(treatment, request.getMedDoses());
    }

    private void mapFields(Treatment treatment, TreatmentCreateRequest request) {
        treatment.setComment(request.getComment());
        treatment.setRank(request.getRank());

        if (request.getTypeId() != null) {
            treatment.setType(typeService.findById(request.getTypeId()));
        }
    }

    private void updateMedDoses(Treatment treatment, List<MedDoseCreateRequest> medDoseRequests) {
        Map<Long, MedDose> existingMap = treatment.getMedDoses().stream()
                .filter(m -> m.getId() != null)
                .collect(Collectors.toMap(MedDose::getId, m -> m));

        Set<MedDose> updatedDoses = new HashSet<>();

        if (medDoseRequests != null) {
            for (MedDoseCreateRequest req : medDoseRequests) {
                MedDose medDose;

                // Reuse existing doses, create new ones as needed
                if (req.getId() != null && existingMap.containsKey(req.getId())) {
                    medDose = existingMap.get(req.getId());
                } else {
                    medDose = new MedDose();
                    medDose.setTreatment(treatment);
                }

                medDose.setDose(req.getDose());
                medDose.setRank(req.getRank());
                medDose.setComment(req.getComment());

                if (req.getAntiInfectivesId() != null) {
                    medDose.setAntiInfective(antiInfectiveService.findById(req.getAntiInfectivesId()));
                }

                updatedDoses.add(medDose);
            }
        }

        // Update the collection (Orphan Removal will delete items not in updatedDoses)
        treatment.getMedDoses().clear();
        treatment.getMedDoses().addAll(updatedDoses);
    }

    public void deleteTreatment(Long treatmentId) {
        Treatment existing = findById(treatmentId);
        if (existing.getType() != null) {
            existing.getType().getTreatments().remove(existing);
        }
        treatmentRepository.delete(existing);
    }

    // ---------------- SEARCH & PAGINATION ----------------

    public Page<Treatment> createPage(TreatmentPageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "rank");
        List<Specification<Treatment>> specs = new ArrayList<>();

        if (request.getComment() != null) specs.add(TreatmentSpecification.commentContains(request.getComment()));
        if (request.getTypeId() != null) specs.add(TreatmentSpecification.hasType(request.getTypeId()));
        if (request.getRank() != null) specs.add(TreatmentSpecification.hasRank(request.getRank()));

        Specification<Treatment> spec = PaginationUtils.combineSpecifications(specs, request);
        return treatmentRepository.findAll(spec, pageable);
    }

    public TreatmentResponse getTreatmentById(Long id) {
        return mapper.toResponse(treatmentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Treatment not found with id: " + id)));
    }

    public List<TreatmentResponse> getPagedList(TreatmentPageRequest request) {
        return createPage(request).getContent().stream().map(mapper::toResponse).toList();
    }

    public Page<TreatmentResponse> getPage(TreatmentPageRequest request) {
        return createPage(request).map(mapper::toResponse);
    }

    public Treatment findById(Long id) {
        return treatmentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Treatment not found!"));
    }
}




