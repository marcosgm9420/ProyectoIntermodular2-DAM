package org.vulnfollowup.service;

import org.springframework.stereotype.Service;
import org.vulnfollowup.dao.VulnerabilityQueryDao;

import java.util.LinkedHashMap;
import java.util.Map;

/** Datos del dashboard: vulnerabilidades por severidad y por estado. */
@Service
public class DashboardService {

    private final VulnerabilityQueryDao queryDao;

    public DashboardService(VulnerabilityQueryDao queryDao) {
        this.queryDao = queryDao;
    }

    public Map<String, Object> summary() {
        Map<String, Long> bySeverity = queryDao.countBySeverity();
        Map<String, Long> byStatus = queryDao.countByStatus();
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("bySeverity", bySeverity);
        result.put("byStatus", byStatus);
        return result;
    }
}
