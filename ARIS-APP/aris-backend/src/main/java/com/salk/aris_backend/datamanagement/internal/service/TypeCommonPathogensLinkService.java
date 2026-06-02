package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.datamanagement.internal.entity.CommonPathogen;
import com.salk.aris_backend.datamanagement.internal.entity.Type;
import com.salk.aris_backend.datamanagement.internal.entity.TypeCommonPathogenLink;
import com.salk.aris_backend.datamanagement.internal.repository.TypeCommonPathogensLinkRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TypeCommonPathogensLinkService {

    private final TypeCommonPathogensLinkRepository linkRepository;
    private final TypeService typeService;
    private final CommonPathogenService commonPathogenService;

    public TypeCommonPathogensLinkService(TypeCommonPathogensLinkRepository linkRepository,
                                          @Lazy TypeService typeService,
                                          CommonPathogenService commonPathogenService) {
        this.linkRepository = linkRepository;
        this.typeService = typeService;
        this.commonPathogenService = commonPathogenService;
    }

    /**
     * Links a Pathogen to a Type if the link does not already exist.
     */
    public TypeCommonPathogenLink link(Long typeId, Long pathogenId) {
        // Validate existence of both entities
        Type type = typeService.findById(typeId);
        CommonPathogen pathogen = commonPathogenService.findById(pathogenId);

        // Check for existing link to prevent duplicates
        return linkRepository.findByTypeIdAndCommonPathogenId(typeId, pathogenId)
                .orElseGet(() -> {
                    TypeCommonPathogenLink newLink = createNewLink(type, pathogen);
                    return linkRepository.save(newLink);
                });
    }

    public TypeCommonPathogenLink createNewLink(Type type, CommonPathogen cp){
        TypeCommonPathogenLink newLink = new TypeCommonPathogenLink();
        newLink.setType(type);
        newLink.setCommonPathogen(cp);
        return newLink;
    }

    /**
     * Unlinks a Pathogen from a Type.
     */
    public void unlink(Long typeId, Long pathogenId) {
        TypeCommonPathogenLink link = linkRepository.findByTypeIdAndCommonPathogenId(typeId, pathogenId)
                .orElseThrow(() -> new EntityNotFoundException("Link not found between Type " + typeId + " and Pathogen " + pathogenId));
        linkRepository.delete(link);
    }

    /**
     * Retrieves all links for a specific Type.
     */
    public List<TypeCommonPathogenLink> getLinksByType(Long typeId) {
        return linkRepository.findAllByTypeId(typeId);
    }

    public List<TypeCommonPathogenLink> getAllLinks() {
        return linkRepository.findAll();
    }

    public TypeCommonPathogenLink getLinkById(Long id) {
        return linkRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Link not found with id: " + id));
    }

    public void deleteLinkById(Long id) {
        if (!linkRepository.existsById(id)) {
            throw new EntityNotFoundException("Link not found with id: " + id);
        }
        linkRepository.deleteById(id);
    }
}

