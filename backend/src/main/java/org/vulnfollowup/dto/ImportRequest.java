package org.vulnfollowup.dto;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo de POST /api/import: nombre del fichero dentro de la carpeta data/. */
public record ImportRequest(@NotBlank String fileName) {
}
