package com.salk.aris_backend.datamanagement.internal.repository;

import com.salk.aris_backend.datamanagement.internal.entity.TypeCommonPathogenLink;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TypeCommonPathogensLinkRepository extends JpaRepository<TypeCommonPathogenLink, Long> {
    Optional<TypeCommonPathogenLink> findByTypeIdAndCommonPathogenId(Long typeId, Long pathogenId);
    List<TypeCommonPathogenLink> findAllByTypeId(Long typeId);
}

