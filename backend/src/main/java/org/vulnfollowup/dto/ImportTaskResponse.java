package org.vulnfollowup.dto;

import org.vulnfollowup.service.ImportTask;

import java.time.LocalDateTime;
import java.util.List;

/** Lo que ve el cliente de una importacion. */
public record ImportTaskResponse(long id,
                                 String fileName,
                                 String status,
                                 int totalRecords,
                                 int importedRecords,
                                 List<String> errors,
                                 LocalDateTime createdAt,
                                 LocalDateTime finishedAt) {

    public static ImportTaskResponse from(ImportTask task) {
        return new ImportTaskResponse(task.getId(), task.getFileName(), task.getStatus().name(),
                task.getTotalRecords(), task.getImportedRecords(), task.getErrors(),
                task.getCreatedAt(), task.getFinishedAt());
    }
}
