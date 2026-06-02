package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.MedDoseCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.MedDosePageRequest;
import com.salk.aris_backend.datamanagement.api.response.MedDoseResponse;
import com.salk.aris_backend.datamanagement.internal.entity.MedDose;
import com.salk.aris_backend.datamanagement.internal.entity.Treatment;
import com.salk.aris_backend.datamanagement.internal.mapper.MedDoseMapper;
import com.salk.aris_backend.datamanagement.internal.repository.MedDoseRepository;
import com.salk.aris_backend.datamanagement.internal.specification.MedDoseSpecification;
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
public class MedDoseService {

    private final MedDoseRepository medDoseRepository;
    private final AntiInfectiveService antiInfectiveService;
    private final TreatmentService treatmentService;
    private final MedDoseMapper mapper;



    public MedDoseService(MedDoseRepository medDoseRepository,
                          AntiInfectiveService antiInfectiveService,
                          TreatmentService treatmentService,
                          MedDoseMapper mapper) {
        this.medDoseRepository = medDoseRepository;
        this.antiInfectiveService = antiInfectiveService;
        this.treatmentService = treatmentService;
        this.mapper = mapper;
    }

    // ---------------- CRUD OPERATIONS ----------------

    public MedDoseResponse createFromDTO(MedDoseCreateRequest request) {
        // Enforce rule: MedDose must have a parent Treatment
        if (request.getTreatmentId() == null) {
            throw new IllegalArgumentException("MedDose creation requires a valid Treatment ID.");
        }

        Treatment treatment = treatmentService.findById(request.getTreatmentId());

        MedDose medDose = new MedDose();

        // Map basic fields
        updateMedDoseFromDTO(medDose, request);

        // Link to parent Treatment (Uses helper method to ensure bidirectional consistency)
        treatment.addMedDose(medDose);

        return mapper.toResponse(medDoseRepository.save(medDose));
    }

    public MedDoseResponse update(Long id, MedDoseCreateRequest request) {
        MedDose existing = medDoseRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("MedDose not found with id: " + id));
        return mapper.toResponse(updateMedDoseFromDTO(existing, request));
    }

    private MedDose updateMedDoseFromDTO(MedDose medDose, MedDoseCreateRequest request) {
        medDose.setDose(request.getDose());
        medDose.setRank(request.getRank());
        medDose.setComment(request.getComment());

        if (request.getAntiInfectivesId() != null) {
            medDose.setAntiInfective(antiInfectiveService.findById(request.getAntiInfectivesId()));
        }

        return medDoseRepository.save(medDose);
    }

    public void delete(Long medDoseId) {
        MedDose medDose = medDoseRepository.findById(medDoseId)
                .orElseThrow(() -> new EntityNotFoundException("MedDose not found"));

        // Remove bidirectional link before deletion
        if (medDose.getTreatment() != null) {
            medDose.getTreatment().removeMedDose(medDose);
        }
        medDoseRepository.delete(medDose);
    }

    // ---------------- SEARCH & PAGINATION ----------------

    public Page<MedDose> createPage(MedDosePageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "rank");
        List<Specification<MedDose>> specs = new ArrayList<>();

        if (request.getDose() != null) specs.add(MedDoseSpecification.doseContains(request.getDose()));
        if (request.getTreatmentId() != null) specs.add(MedDoseSpecification.hasTreatment(request.getTreatmentId()));

        if (request.getAntiInfectiveId() != null) specs.add(MedDoseSpecification.hasAntiinfectiveId(request.getAntiInfectiveId()));
        if (request.getComment() != null) specs.add(MedDoseSpecification.commentContains(request.getComment()));
        

        Specification<MedDose> spec = PaginationUtils.combineSpecifications(specs, request);
        return medDoseRepository.findAll(spec, pageable);
    }

    public List<MedDoseResponse> getPagedList(MedDosePageRequest request) {
        return createPage(request).getContent().stream().map(mapper::toResponse).toList();
    }
    public Page<MedDoseResponse> getPage(MedDosePageRequest request) {
        return createPage(request).map(mapper::toResponse);
    }


    public int getPageCount(MedDosePageRequest request) {
        return createPage(request).getTotalPages();
    }

    public MedDose getById(Long id) {
        return medDoseRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("MedDose not found with id: " + id));
    }
}




