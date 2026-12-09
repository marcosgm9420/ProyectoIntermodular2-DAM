package org.vulnfollowup.service;

import java.nio.file.Path;
import java.util.List;

/**
 * Contrato entre la Parte 2 (lanza la importacion en segundo plano)
 * y la Parte 1 (importa de verdad el fichero en una transaccion con rollback).
 */
public interface JsonImporter {

    ImportResult importFile(Path file);

    /** Resultado de una importacion: si errors no esta vacia, no se guardo nada (rollback). */
    record ImportResult(int totalRecords, int importedRecords, List<String> errors) {
    }
}
