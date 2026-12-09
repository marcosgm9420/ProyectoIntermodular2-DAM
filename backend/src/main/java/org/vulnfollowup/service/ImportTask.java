package org.vulnfollowup.service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Estado de una importacion lanzada en segundo plano.
 * La escribe el hilo del pool y la leen los hilos de las peticiones HTTP (GET /api/import/{id}),
 * por eso los campos que cambian son volatile: asi cada hilo ve siempre el ultimo valor escrito.
 */
public class ImportTask {

    public enum Status { PENDING, RUNNING, COMPLETED, FAILED }

    private final long id;
    private final String fileName;
    private final LocalDateTime createdAt = LocalDateTime.now();

    private volatile Status status = Status.PENDING;
    private volatile int totalRecords;
    private volatile int importedRecords;
    private volatile List<String> errors = List.of();
    private volatile LocalDateTime finishedAt;

    public ImportTask(long id, String fileName) {
        this.id = id;
        this.fileName = fileName;
    }

    public void markRunning() {
        status = Status.RUNNING;
    }

    public void finish(JsonImporter.ImportResult result) {
        totalRecords = result.totalRecords();
        importedRecords = result.importedRecords();
        errors = result.errors();
        // El estado se cambia el ultimo: quien lo vea COMPLETED/FAILED ya ve los contadores
        finishedAt = LocalDateTime.now();
        status = result.errors().isEmpty() ? Status.COMPLETED : Status.FAILED;
    }

    public long getId() { return id; }
    public String getFileName() { return fileName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Status getStatus() { return status; }
    public int getTotalRecords() { return totalRecords; }
    public int getImportedRecords() { return importedRecords; }
    public List<String> getErrors() { return errors; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
}
