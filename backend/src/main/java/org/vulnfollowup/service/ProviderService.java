package org.vulnfollowup.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vulnfollowup.dao.VulnerabilityQueryDao;
import org.vulnfollowup.dto.ProviderReport;
import org.vulnfollowup.dto.ProviderRequest;
import org.vulnfollowup.dto.ProviderResponse;
import org.vulnfollowup.dto.VulnerabilityResponse;
import org.vulnfollowup.entity.Asset;
import org.vulnfollowup.entity.Criticality;
import org.vulnfollowup.entity.IctProvider;
import org.vulnfollowup.exception.ConflictException;
import org.vulnfollowup.exception.NotFoundException;
import org.vulnfollowup.repository.AssetRepository;
import org.vulnfollowup.repository.IctProviderRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Proveedores TIC (DORA): alta, consulta, regla "proveedor en riesgo"
 * e informe de vulnerabilidades pendientes.
 */
@Service
public class ProviderService {

    private final IctProviderRepository providerRepository;
    private final AssetRepository assetRepository;
    private final VulnerabilityQueryDao queryDao;

    public ProviderService(IctProviderRepository providerRepository, AssetRepository assetRepository,
                           VulnerabilityQueryDao queryDao) {
        this.providerRepository = providerRepository;
        this.assetRepository = assetRepository;
        this.queryDao = queryDao;
    }

    @Transactional(readOnly = true)
    public List<ProviderResponse> findAll() {
        return providerRepository.findAll().stream()
                .sorted(Comparator.comparing(IctProvider::getCode))
                .map(p -> toResponse(p, queryDao.findPendingByProvider(p.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProviderResponse findById(Long id) {
        IctProvider provider = get(id);
        return toResponse(provider, queryDao.findPendingByProvider(id));
    }

    @Transactional
    public ProviderResponse create(ProviderRequest request) {
        if (providerRepository.findByCode(request.code()).isPresent()) {
            throw new ConflictException("Ya existe un proveedor con el codigo " + request.code());
        }
        if (providerRepository.existsByName(request.name())) {
            throw new ConflictException("Ya existe un proveedor llamado " + request.name());
        }
        if (request.contractEnd() != null && request.contractEnd().isBefore(request.contractStart())) {
            throw new IllegalArgumentException("contractEnd no puede ser anterior a contractStart");
        }

        IctProvider p = new IctProvider();
        p.setCode(request.code());
        p.setName(request.name());
        p.setServiceProvided(request.serviceProvided());
        p.setCriticality(Criticality.valueOf(request.criticality()));
        p.setContractRef(request.contractRef());
        p.setContractStart(request.contractStart());
        p.setContractEnd(request.contractEnd());
        p.setNextReviewDate(request.nextReviewDate());
        p.setContactName(request.contactName());
        p.setContactEmail(request.contactEmail());
        if (request.assetIds() != null) {
            for (Long assetId : request.assetIds()) {
                Asset asset = assetRepository.findById(assetId)
                        .orElseThrow(() -> new IllegalArgumentException("No existe el activo " + assetId));
                p.getAssets().add(asset);
            }
        }
        IctProvider saved = providerRepository.save(p);
        return toResponse(saved, saved.getAssets().isEmpty() ? List.of() : queryDao.findPendingByProvider(saved.getId()));
    }

    /** Informe del proveedor: vulnerabilidades sin resolver de sus activos, por severidad y fecha objetivo. */
    @Transactional(readOnly = true)
    public ProviderReport report(Long id) {
        IctProvider provider = get(id);
        List<VulnerabilityResponse> pending = queryDao.findPendingByProvider(id);
        return new ProviderReport(toResponse(provider, pending), pending.size(), pending);
    }

    /**
     * Regla de negocio "proveedor en riesgo":
     *  - es CRITICAL y alguno de sus activos tiene vulnerabilidades CRITICAL sin resolver, o
     *  - tiene la revision periodica vencida.
     */
    List<String> riskReasons(IctProvider provider, List<VulnerabilityResponse> pending) {
        List<String> reasons = new ArrayList<>();
        if (provider.getNextReviewDate().isBefore(LocalDate.now())) {
            reasons.add("Revision vencida desde " + provider.getNextReviewDate());
        }
        long critical = pending.stream().filter(v -> "CRITICAL".equals(v.severity())).count();
        if (provider.getCriticality() == Criticality.CRITICAL && critical > 0) {
            reasons.add("Proveedor critico con " + critical + " vulnerabilidades criticas sin resolver");
        }
        return reasons;
    }

    private IctProvider get(Long id) {
        return providerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el proveedor " + id));
    }

    private ProviderResponse toResponse(IctProvider p, List<VulnerabilityResponse> pending) {
        List<String> reasons = riskReasons(p, pending);
        List<Long> assetIds = p.getAssets().stream().map(Asset::getId).sorted().toList();
        return new ProviderResponse(p.getId(), p.getCode(), p.getName(), p.getServiceProvided(),
                p.getCriticality().name(), p.getContractRef(), p.getContractStart(), p.getContractEnd(),
                p.getNextReviewDate(), p.getContactName(), p.getContactEmail(), assetIds,
                !reasons.isEmpty(), reasons);
    }
}
