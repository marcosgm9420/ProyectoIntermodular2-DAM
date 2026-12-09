package org.vulnfollowup.dto;

import java.util.List;

/**
 * Formato comun de error de toda la API: { "code", "message", "details" }.
 * code    -> codigo corto para el cliente (VALIDATION_ERROR, NOT_FOUND...)
 * message -> explicacion para una persona
 * details -> lista de problemas concretos (p. ej. un campo invalido por linea)
 */
public record ErrorResponse(String code, String message, List<String> details) {
}
