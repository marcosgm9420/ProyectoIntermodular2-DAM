package org.vulnfollowup.service;

/** Resultado de una importacion correcta. */
public record ImportResult(int totalRecords, int importedRecords) {
}
