package org.vulnfollowup.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;

/**
 * PROVISIONAL: solo comprueba que el fichero es una lista JSON y cuenta los registros.
 * No guarda nada en la base de datos.
 * Se borra cuando este el importador transaccional de la Parte 1 (Guille),
 * que implementara la misma interfaz JsonImporter.
 */
@Service
public class ProvisionalJsonImporter implements JsonImporter {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public ImportResult importFile(Path file) {
        try {
            JsonNode root = mapper.readTree(file.toFile());
            if (!root.isArray()) {
                return new ImportResult(0, 0, List.of("El fichero debe contener una lista JSON"));
            }
            return new ImportResult(root.size(), root.size(), List.of());
        } catch (Exception e) {
            return new ImportResult(0, 0, List.of("No se puede leer el JSON: " + e.getMessage()));
        }
    }
}
