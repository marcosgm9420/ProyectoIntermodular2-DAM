package org.vulnfollowup.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.vulnfollowup.dto.ImportRequest;
import org.vulnfollowup.dto.ImportTaskResponse;
import org.vulnfollowup.service.ImportTaskService;

@RestController
@RequestMapping("/api/import")
public class ImportController {

    private final ImportTaskService importTaskService;

    public ImportController(ImportTaskService importTaskService) {
        this.importTaskService = importTaskService;
    }

    // 202 Accepted: la importacion se ha aceptado pero todavia no ha terminado
    @PostMapping
    public ResponseEntity<ImportTaskResponse> launch(@Valid @RequestBody ImportRequest request) {
        var task = importTaskService.launch(request.fileName());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ImportTaskResponse.from(task));
    }

    // El cliente consulta aqui hasta ver COMPLETED o FAILED (con el informe de errores)
    @GetMapping("/{id}")
    public ImportTaskResponse status(@PathVariable long id) {
        return ImportTaskResponse.from(importTaskService.find(id));
    }
}
