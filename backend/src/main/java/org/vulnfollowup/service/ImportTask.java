package org.vulnfollowup.service;

import java.util.List;

/**
 * Estado de una importacion. Es un record, asi que no se puede modificar:
 * cada vez que cambia el estado se guarda una tarea nueva en el mapa.
 * status: PENDING, RUNNING, COMPLETED o FAILED
 */
public record ImportTask(int id, String fileName, String status, int totalRecords, List<String> errors) {
}
