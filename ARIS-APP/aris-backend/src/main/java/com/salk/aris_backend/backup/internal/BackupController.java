package com.salk.aris_backend.backup.internal;

import com.salk.aris_backend.common.AuthorityDefinitions.CanBackupTrigger;
import com.salk.aris_backend.common.AuthorityDefinitions.CanBackupCreate;
import com.salk.aris_backend.common.AuthorityDefinitions.CanBackupRestore;
import com.salk.aris_backend.common.AuthorityDefinitions.CanBackupDelete;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin/backup")
class BackupController {

    private final BackupService backupService;

    BackupController(BackupService backupService) {
        this.backupService = backupService;
    }

    @CanBackupTrigger
    @GetMapping
    public List<BackupRecord> list() {
        return backupService.listBackups();
    }

    @CanBackupTrigger
    @PostMapping
    public ResponseEntity<BackupRecord> trigger(@AuthenticationPrincipal UserDetails user) {
        BackupRecord record = backupService.createBackup(BackupType.MANUAL, user.getUsername());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(record);
    }

    @CanBackupCreate
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<BackupRecord> upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails user) throws Exception {
        BackupRecord record = backupService.uploadBackup(file, user.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(record);
    }

    @CanBackupTrigger
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) throws Exception {
        Resource resource = backupService.downloadBackup(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @CanBackupRestore
    @PostMapping("/{id}/restore")
    public ResponseEntity<Void> restore(@PathVariable Long id) {
        backupService.initiateRestore(id);
        return ResponseEntity.accepted().build();
    }

    @CanBackupDelete
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        backupService.deleteBackup(id);
        return ResponseEntity.noContent().build();
    }
}
