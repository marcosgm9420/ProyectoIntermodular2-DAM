package org.vulnfollowup.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.vulnfollowup.dto.ProviderReport;
import org.vulnfollowup.dto.ProviderRequest;
import org.vulnfollowup.dto.ProviderResponse;
import org.vulnfollowup.service.ProviderService;

import java.util.List;

// Permisos (Parte 3): solo ADMIN crea proveedores; ANALYST y VIEWER solo consultan
@RestController
@RequestMapping("/api/providers")
public class ProviderController {

    private final ProviderService providerService;

    public ProviderController(ProviderService providerService) {
        this.providerService = providerService;
    }

    @GetMapping
    public List<ProviderResponse> list() {
        return providerService.findAll();
    }

    @GetMapping("/{id}")
    public ProviderResponse get(@PathVariable Long id) {
        return providerService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProviderResponse create(@Valid @RequestBody ProviderRequest request) {
        return providerService.create(request);
    }

    // Informe de vulnerabilidades pendientes de los activos del proveedor
    @GetMapping("/{id}/report")
    public ProviderReport report(@PathVariable Long id) {
        return providerService.report(id);
    }
}
