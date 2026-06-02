package com.salk.aris_backend.datamanagement.internal.repository;

import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RouteRepository extends JpaRepository<Route, Long>, JpaSpecificationExecutor<Route> {
    Optional<Route> findByNameIgnoreCase(String name);
}

