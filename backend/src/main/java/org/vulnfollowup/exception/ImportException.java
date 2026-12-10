package org.vulnfollowup.exception;

import java.util.List;

/**
 * La importacion se ha rechazado. Al ser RuntimeException, Spring hace
 * rollback de la transaccion y no se guarda ningun registro del fichero.
 */
public class ImportException extends RuntimeException {

    private final int totalRecords;
    private final List<String> errors;

    public ImportException(int totalRecords, List<String> errors) {
        super("Importacion rechazada: " + errors.size() + " errores en " + totalRecords + " registros");
        this.totalRecords = totalRecords;
        this.errors = errors;
    }

    public int getTotalRecords() {
        return totalRecords;
    }

    public List<String> getErrors() {
        return errors;
    }
}
