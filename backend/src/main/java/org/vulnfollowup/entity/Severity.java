package org.vulnfollowup.entity;

import java.math.BigDecimal;

// Escala cualitativa de CVSS Base
public enum Severity {
    NONE, LOW, MEDIUM, HIGH, CRITICAL;

    public static Severity fromScore(BigDecimal score) {
        double s = score.doubleValue();
        if (s == 0.0) return NONE;
        if (s < 4.0) return LOW;
        if (s < 7.0) return MEDIUM;
        if (s < 9.0) return HIGH;
        return CRITICAL;
    }
}
