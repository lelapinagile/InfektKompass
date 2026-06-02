package com.salk.aris_backend.usermanagement.internal.repository;

import com.salk.aris_backend.usermanagement.internal.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long>, JpaSpecificationExecutor<Department> {

    /**
     * Returns true if potentialDescendantId is a descendant of ancestorId
     * (i.e. ancestorId is a direct or indirect ancestor of potentialDescendantId).
     * Walks the tree DOWNWARD from ancestorId.
     */
    @Query(value = """
    WITH RECURSIVE Subtree AS (
        SELECT department_id
        FROM user_management.departments
        WHERE department_id = :ancestorId
        UNION ALL
        SELECT d.department_id
        FROM user_management.departments d
        INNER JOIN Subtree s ON d.superdivision_id = s.department_id
    )
    SELECT EXISTS (SELECT 1 FROM Subtree WHERE department_id = :potentialDescendantId AND department_id != :ancestorId)
    """, nativeQuery = true)
    boolean isAncestor(@Param("ancestorId") Long ancestorId, @Param("potentialDescendantId") Long potentialDescendantId);

    /**
     * Returns all nodes in the subtree rooted at rootId (inclusive), using a recursive CTE.
     */
    @Query(value = """
    WITH RECURSIVE dept_tree AS (
        SELECT * FROM user_management.departments
        WHERE department_id = :rootId
        UNION ALL
        SELECT d.* FROM user_management.departments d
        INNER JOIN dept_tree dt ON d.superdivision_id = dt.department_id
    )
    SELECT * FROM dept_tree
    """, nativeQuery = true)
    List<Department> findAllDescendants(@Param("rootId") Long rootId);

    /**
     * Returns all root departments (those with no parent).
     */
    @Query("SELECT d FROM Department d WHERE d.parentDepartment IS NULL")
    List<Department> findAllRoots();

    /**
     * Returns direct children of a given parent.
     */
    List<Department> findByParentDepartment_DepartmentId(Long parentId);

    boolean existsByName(String name);
}


