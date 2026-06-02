package com.salk.aris_backend.usermanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.usermanagement.api.DepartmentCreateRequest;
import com.salk.aris_backend.usermanagement.api.DepartmentPageRequest;
import com.salk.aris_backend.usermanagement.api.DepartmentResponse;
import com.salk.aris_backend.usermanagement.api.DepartmentTreeResponse;
import com.salk.aris_backend.usermanagement.api.UserResponse;
import com.salk.aris_backend.usermanagement.internal.entity.Department;
import com.salk.aris_backend.usermanagement.internal.entity.UserDepartment;
import com.salk.aris_backend.usermanagement.internal.mapper.DepartmentMapper;
import com.salk.aris_backend.usermanagement.internal.mapper.UserMapper;
import com.salk.aris_backend.usermanagement.internal.service.DepartmentService;
import com.salk.aris_backend.usermanagement.internal.service.UserDepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/departments")
@Tag(name = "Abteilungsverwaltung", description = "CRUD-Operationen für Abteilungen inkl. Hierarchie und Benutzerzuordnungen")
public class DepartmentController {

    private final DepartmentService departmentService;
    private final UserDepartmentService userDepartmentService;
    private final DepartmentMapper departmentMapper;
    private final UserMapper userMapper;

    public DepartmentController(
            DepartmentService departmentService,
            UserDepartmentService userDepartmentService,
            DepartmentMapper departmentMapper,
            UserMapper userMapper) {
        this.departmentService = departmentService;
        this.userDepartmentService = userDepartmentService;
        this.departmentMapper = departmentMapper;
        this.userMapper = userMapper;
    }

    // ----------------------------------------
    // CRUD
    // ----------------------------------------

    @Operation(summary = "Neue Abteilung erstellen", description = "Legt eine neue Abteilung an.")
    @ApiResponse(responseCode = "201", description = "Abteilung erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanDeptCreate
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody DepartmentCreateRequest request) {
        Department created = departmentService.createDepartment(request);
        return new ResponseEntity<>(departmentMapper.toResponse(created), HttpStatus.CREATED);
    }

    @Operation(summary = "Abteilung aktualisieren", description = "Aktualisiert eine bestehende Abteilung inkl. optionaler Eltern-Neuzuweisung.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Abteilung erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Abteilung nicht gefunden")
    })
    @PutMapping("/{id}")
    @AuthorityDefinitions.CanDeptUpdate
    public ResponseEntity<DepartmentResponse> updateDepartment(
            @Parameter(description = "Abteilungs-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody DepartmentCreateRequest request) {
        Department updated = departmentService.updateDepartment(id, request);
        return ResponseEntity.ok(departmentMapper.toResponse(updated));
    }

    @Operation(summary = "Alle Abteilungen abrufen", description = "Gibt eine flache Liste aller vorhandenen Abteilungen zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    @AuthorityDefinitions.CanDeptRead
    public ResponseEntity<List<DepartmentResponse>> getAllDepartments() {
        List<DepartmentResponse> departments = departmentService.getAllDepartments().stream()
                .map(departmentMapper::toResponse).toList();
        return ResponseEntity.ok(departments);
    }

    @Operation(summary = "Abteilung nach ID abrufen", description = "Gibt eine einzelne Abteilung anhand ihrer ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Abteilung gefunden"),
        @ApiResponse(responseCode = "404", description = "Abteilung nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanDeptRead
    public ResponseEntity<DepartmentResponse> getDepartmentById(
            @Parameter(description = "Abteilungs-ID", required = true) @PathVariable Long id) {
        return departmentService.getDepartmentById(id)
                .map(d -> ResponseEntity.ok(departmentMapper.toResponse(d)))
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Abteilung löschen", description = "Löscht eine Abteilung anhand ihrer ID.")
    @ApiResponse(responseCode = "204", description = "Abteilung erfolgreich gelöscht")
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanDeptDelete
    public ResponseEntity<Void> deleteDepartment(
            @Parameter(description = "Abteilungs-ID", required = true) @PathVariable Long id) {
        departmentService.deleteDepartment(id);
        return ResponseEntity.noContent().build();
    }

    // ----------------------------------------
    // SEARCH & PAGINATION (INTERNAL)
    // ----------------------------------------

    @Operation(summary = "Abteilungen suchen (paginiert)", description = "Durchsucht Abteilungen nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<DepartmentResponse>> searchDepartments(@RequestBody DepartmentPageRequest request) {
        return ResponseEntity.ok(departmentService.getPagedList(request));
    }

    @Operation(summary = "Abteilungen suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<PagedResponse<DepartmentResponse>> getDepartmentPage(@RequestBody DepartmentPageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(departmentService.getPageForController(request)));
    }

    @Operation(summary = "Seitenanzahl für Abteilungssuche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Abteilungssuche zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody DepartmentPageRequest request) {
        return ResponseEntity.ok(Map.of("pageCount", departmentService.getPageCount(request)));
    }

    // ----------------------------------------
    // TREE STRUCTURE
    // ----------------------------------------

    @Operation(summary = "Alle Root-Abteilungen", description = "Gibt alle Abteilungen ohne übergeordnete Abteilung zurück.")
    @ApiResponse(responseCode = "200", description = "Root-Abteilungen erfolgreich abgerufen")
    @GetMapping("/roots")
    @AuthorityDefinitions.CanDeptRead
    public ResponseEntity<List<DepartmentResponse>> getRootDepartments() {
        List<DepartmentResponse> roots = departmentService.getAllRootDepartments().stream()
                .map(departmentMapper::toResponse).toList();
        return ResponseEntity.ok(roots);
    }

    @Operation(summary = "Teilbaum einer Abteilung", description = "Gibt die vollständige Baumstruktur ab der angegebenen Abteilung zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Baum erfolgreich abgerufen"),
        @ApiResponse(responseCode = "404", description = "Abteilung nicht gefunden")
    })
    @GetMapping("/{id}/tree")
    @AuthorityDefinitions.CanDeptRead
    public ResponseEntity<DepartmentTreeResponse> getDepartmentTree(
            @Parameter(description = "Abteilungs-ID (Wurzel des Teilbaums)", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(departmentService.getTree(id));
    }

    @Operation(summary = "Untergeordnete Abteilungen abrufen", description = "Gibt alle direkten Unterabteilungen einer Abteilung zurück.")
    @ApiResponse(responseCode = "200", description = "Unterabteilungen erfolgreich abgerufen")
    @GetMapping("/parent/{parentId}/children")
    @AuthorityDefinitions.CanDeptRead
    public ResponseEntity<List<DepartmentResponse>> getDepartmentsOfParent(
            @Parameter(description = "ID der übergeordneten Abteilung", required = true) @PathVariable Long parentId) {
        List<DepartmentResponse> children = departmentService.getDepartmentsOfParent(parentId).stream()
                .map(departmentMapper::toResponse).toList();
        return ResponseEntity.ok(children);
    }

    @Operation(summary = "ID der übergeordneten Abteilung", description = "Gibt die ID der übergeordneten Abteilung zurück.")
    @ApiResponse(responseCode = "200", description = "Parent-ID erfolgreich abgerufen")
    @GetMapping("/{departmentId}/parent")
    @AuthorityDefinitions.CanDeptRead
    public ResponseEntity<Long> getParentId(
            @Parameter(description = "Abteilungs-ID", required = true) @PathVariable Long departmentId) {
        Long parentId = departmentService.getParentIdFromDepartment(departmentId);
        return ResponseEntity.ok(parentId);
    }

    @Operation(summary = "Geschwister-Abteilungen abrufen", description = "Gibt alle Abteilungen mit derselben übergeordneten Abteilung zurück.")
    @ApiResponse(responseCode = "200", description = "Geschwister-Abteilungen erfolgreich abgerufen")
    @GetMapping("/{departmentId}/siblings")
    @AuthorityDefinitions.CanDeptRead
    public ResponseEntity<List<DepartmentResponse>> getSiblingsOfDepartment(
            @Parameter(description = "Abteilungs-ID", required = true) @PathVariable Long departmentId) {
        List<DepartmentResponse> siblings = departmentService.getSiblingsOfDepartment(departmentId).stream()
                .map(departmentMapper::toResponse).toList();
        return ResponseEntity.ok(siblings);
    }

    // ----------------------------------------
    // PARENT ASSIGNMENT
    // ----------------------------------------

    @Operation(summary = "Übergeordnete Abteilung zuweisen", description = "Setzt die übergeordnete Abteilung einer Abteilung.")
    @ApiResponse(responseCode = "200", description = "Übergeordnete Abteilung erfolgreich zugewiesen")
    @PutMapping("/{childId}/parent/{parentId}")
    @AuthorityDefinitions.CanDeptUpdate
    public ResponseEntity<Void> assignParentToChild(
            @Parameter(description = "ID der untergeordneten Abteilung", required = true) @PathVariable Long childId,
            @Parameter(description = "ID der übergeordneten Abteilung", required = true) @PathVariable Long parentId) {
        departmentService.assignParentToChild(childId, parentId);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Übergeordnete Abteilung entfernen", description = "Entfernt die übergeordnete Abteilung, sodass die Abteilung zur Root-Abteilung wird.")
    @ApiResponse(responseCode = "204", description = "Eltern-Beziehung erfolgreich entfernt")
    @DeleteMapping("/{childId}/parent")
    @AuthorityDefinitions.CanDeptUpdate
    public ResponseEntity<Void> removeParentFromChild(
            @Parameter(description = "ID der untergeordneten Abteilung", required = true) @PathVariable Long childId) {
        departmentService.removeChildFromParent(childId);
        return ResponseEntity.noContent().build();
    }

    // ----------------------------------------
    // USER ↔ DEPARTMENT MEMBERSHIP
    // ----------------------------------------

    @Operation(summary = "Benutzer zu Abteilung hinzufügen", description = "Fügt einen Benutzer einer Abteilung hinzu.")
    @ApiResponse(responseCode = "200", description = "Benutzer erfolgreich der Abteilung hinzugefügt")
    @PostMapping("/{departmentId}/users/{userId}")
    @AuthorityDefinitions.CanDeptUpdate
    public ResponseEntity<UserDepartment> addUserToDepartment(
            @Parameter(description = "Abteilungs-ID", required = true) @PathVariable Long departmentId,
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long userId) {
        UserDepartment membership = userDepartmentService.addUserToDepartment(userId, departmentId);
        return ResponseEntity.ok(membership);
    }

    @Operation(summary = "Benutzer aus Abteilung entfernen", description = "Entfernt einen Benutzer aus einer Abteilung.")
    @ApiResponse(responseCode = "204", description = "Benutzer erfolgreich aus der Abteilung entfernt")
    @DeleteMapping("/{departmentId}/users/{userId}")
    @AuthorityDefinitions.CanDeptUpdate
    public ResponseEntity<Void> removeUserFromDepartment(
            @Parameter(description = "Abteilungs-ID", required = true) @PathVariable Long departmentId,
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long userId) {
        userDepartmentService.removeUserFromDepartment(userId, departmentId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Alle Benutzer einer Abteilung", description = "Gibt alle Benutzer zurück, die einer bestimmten Abteilung zugeordnet sind.")
    @ApiResponse(responseCode = "200", description = "Benutzerliste erfolgreich abgerufen")
    @GetMapping("/{departmentId}/users")
    @AuthorityDefinitions.CanDeptRead
    public ResponseEntity<List<UserResponse>> getUsersInDepartment(
            @Parameter(description = "Abteilungs-ID", required = true) @PathVariable Long departmentId) {
        List<UserDepartment> memberships = userDepartmentService.getUsersInDepartment(departmentId);
        List<UserResponse> users = memberships.stream()
                .map(UserDepartment::getUser)
                .map(userMapper::toResponse)
                .toList();
        return ResponseEntity.ok(users);
    }

    @Operation(summary = "Abteilungen eines Benutzers", description = "Gibt alle Abteilungen zurück, denen ein Benutzer zugeordnet ist.")
    @ApiResponse(responseCode = "200", description = "Abteilungsliste erfolgreich abgerufen")
    @GetMapping("/users/{userId}/departments")
    @AuthorityDefinitions.CanDeptRead
    public ResponseEntity<List<DepartmentResponse>> getDepartmentsForUser(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long userId) {
        List<UserDepartment> memberships = userDepartmentService.getDepartmentsForUser(userId);
        List<DepartmentResponse> departments = memberships.stream()
                .map(UserDepartment::getDepartment)
                .map(departmentMapper::toResponse)
                .toList();
        return ResponseEntity.ok(departments);
    }
}
