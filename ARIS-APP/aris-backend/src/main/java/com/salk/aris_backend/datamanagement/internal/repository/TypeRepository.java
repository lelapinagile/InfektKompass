package com.salk.aris_backend.datamanagement.internal.repository;

import com.salk.aris_backend.datamanagement.internal.entity.Type;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TypeRepository extends JpaRepository<Type, Long>, JpaSpecificationExecutor<Type> {
    @Query(value = """
    WITH RECURSIVE Ancestors AS (
        SELECT id, superdivision_id
        FROM data_management.type
        WHERE id = :parentId
        UNION ALL
        SELECT t.id, t.superdivision_id
        FROM data_management.type t
        INNER JOIN Ancestors a ON t.id = a.superdivision_id
    )
    SELECT EXISTS (SELECT 1 FROM Ancestors WHERE id = :childId)
    """, nativeQuery = true)
    boolean isAncestor(@Param("childId") Long childId, @Param("parentId") Long parentId);


    @Query(value = """
        WITH RECURSIVE type_tree AS (
            -- Anchor: find the starting node
            SELECT * FROM data_management.type
            WHERE id = :rootId
            UNION ALL
            -- Recursive step: join children to the parents found so far
            SELECT t.* FROM data_management.type t
            INNER JOIN type_tree tt ON t.superdivision_id = tt.id
        )
        SELECT * FROM type_tree
        """, nativeQuery = true)
    List<Type> findAllDescendants(@Param("rootId") Long rootId);

    @Query(value = """
        WITH RECURSIVE ancestors AS (
            SELECT id, superdivision_id
            FROM data_management.type
            WHERE id = :typeId
            UNION ALL
            SELECT t.id, t.superdivision_id
            FROM data_management.type t
            INNER JOIN ancestors a ON t.id = a.superdivision_id
        )
        SELECT id FROM ancestors WHERE superdivision_id IS NULL
        """, nativeQuery = true)
    Long findRootAncestorId(@Param("typeId") Long typeId);
}


