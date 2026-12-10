package org.vulnfollowup.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.vulnfollowup.dto.ImportRequest;
import org.vulnfollowup.service.ImportTask;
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
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ImportTask launch(@Valid @RequestBody ImportRequest request) {
        return importTaskService.launch(request.fileName());
    }

    // El cliente consulta aqui hasta ver COMPLETED o FAILED
    @GetMapping("/{id}")
    public ImportTask status(@PathVariable int id) {
        return importTaskService.find(id);
    }
}
