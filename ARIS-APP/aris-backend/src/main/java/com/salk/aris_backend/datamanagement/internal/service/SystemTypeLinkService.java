package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.datamanagement.internal.entity.System;
import com.salk.aris_backend.datamanagement.internal.entity.TypeSystemLink;
import com.salk.aris_backend.datamanagement.internal.entity.Type;
import com.salk.aris_backend.datamanagement.internal.repository.SystemTypeLinkRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class SystemTypeLinkService {

    private final SystemTypeLinkRepository linkRepository;

    public SystemTypeLinkService(SystemTypeLinkRepository linkRepository) {
        this.linkRepository = linkRepository;
    }

    /**
     * Creates a new link between a System and a Type.
     */
    public TypeSystemLink link(System system, Type type) {
        // Check if link already exists to prevent duplicates
        Optional<TypeSystemLink> existing = linkRepository.findBySystemAndType(system, type);
        if (existing.isPresent()) {
            return existing.get();
        }

        TypeSystemLink link = new TypeSystemLink();
        link.setSystem(system);
        link.setType(type);
        return linkRepository.save(link);
    }

    /**
     * Removes a specific link.
     */
    public void unlink(System system, Type type) {
        TypeSystemLink link = linkRepository.findBySystemAndType(system, type)
                .orElseThrow(() -> new EntityNotFoundException("Link not found between System and Type"));
        linkRepository.delete(link);
    }

    /**
     * Finds all links for a specific Type.
     */
    public List<TypeSystemLink> getLinksByType(Type type) {
        return linkRepository.findByType(type);
    }

    /**
     * Finds all links for a specific System.
     */
    public List<TypeSystemLink> getLinksBySystem(System system) {
        return linkRepository.findBySystem(system);
    }

    /**
     * Deletes all links associated with a Type (useful during hard deletes).
     */
    public void deleteAllLinksForType(Type type) {
        List<TypeSystemLink> links = linkRepository.findByType(type);
        linkRepository.deleteAll(links);
    }
}

