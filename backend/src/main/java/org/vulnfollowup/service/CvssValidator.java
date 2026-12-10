package org.vulnfollowup.service;

import org.springframework.stereotype.Component;
import org.vulnfollowup.entity.Severity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Comprueba que una valoracion CVSS sea coherente:
 * version 3.1 o 4.0, vector de esa misma version, nota entre 0 y 10
 * y severidad que corresponda a la nota.
 * (Primera version para el importador; la Parte 3 puede ampliarla
 * para validar tambien cada metrica del vector.)
 */
@Component
public class CvssValidator {

    public List<String> validate(String version, String vector, Double score, String severity) {
        List<String> errors = new ArrayList<>();

        if (!"3.1".equals(version) && !"4.0".equals(version)) {
            errors.add("cvss.version debe ser 3.1 o 4.0");
        }
        if (vector == null || vector.isBlank()) {
            errors.add("cvss.vector es obligatorio");
        } else if (version != null && !vector.startsWith("CVSS:" + version + "/")) {
            errors.add("cvss.vector no corresponde a la version declarada (" + version + ")");
        }

        if (score == null) {
            errors.add("cvss.baseScore es obligatorio");
        } else if (score < 0.0 || score > 10.0) {
            errors.add("cvss.baseScore debe estar entre 0.0 y 10.0");
        }

        Severity expected = null;
        if (score != null && score >= 0.0 && score <= 10.0) {
            expected = Severity.fromScore(BigDecimal.valueOf(score));
        }
        if (severity == null) {
            errors.add("cvss.severity es obligatoria");
        } else if (expected != null && !expected.name().equals(severity)) {
            errors.add("cvss.severity " + severity + " no corresponde a la nota " + score + " (deberia ser " + expected + ")");
        }
        return errors;
    }
}
