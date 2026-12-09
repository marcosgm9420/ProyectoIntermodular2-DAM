package org.vulnfollowup.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.vulnfollowup.exception.NotFoundException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lanza las importaciones JSON en segundo plano y guarda su estado.
 *
 * Recursos compartidos entre hilos y como se protegen:
 *  - tasks:          ConcurrentHashMap -> lo escriben los hilos del pool y lo leen las peticiones HTTP.
 *  - nextId:         AtomicInteger     -> dos peticiones a la vez nunca reciben el mismo id.
 *  - runningImports: AtomicInteger     -> contador de importaciones en curso sin perder sumas.
 */
@Service
public class ImportTaskService {

    private final ExecutorService importExecutor;
    private final Path dataDir;
    private final ObjectMapper mapper = new ObjectMapper();

    private final Map<Integer, ImportTask> tasks = new ConcurrentHashMap<>();
    private final AtomicInteger nextId = new AtomicInteger(1);
    private final AtomicInteger runningImports = new AtomicInteger(0);

    public ImportTaskService(ExecutorService importExecutor, @Value("${app.import.data-dir}") String dataDir) {
        this.importExecutor = importExecutor;
        this.dataDir = Path.of(dataDir);
    }

    /** Crea la tarea, la manda al pool y vuelve enseguida, sin esperar a que termine. */
    public ImportTask launch(String fileName) {
        if (fileName.contains("..") || !fileName.endsWith(".json")) {
            throw new IllegalArgumentException("Nombre de fichero no valido: " + fileName);
        }
        Path file = dataDir.resolve(fileName);
        if (!Files.exists(file)) {
            throw new NotFoundException("No existe el fichero " + fileName);
        }

        int id = nextId.getAndIncrement();
        ImportTask task = new ImportTask(id, fileName, "PENDING", 0, List.of());
        tasks.put(id, task);

        importExecutor.submit(() -> run(id, fileName, file));
        return task;
    }

    public ImportTask find(int id) {
        ImportTask task = tasks.get(id);
        if (task == null) {
            throw new NotFoundException("No existe la importacion " + id);
        }
        return task;
    }

    public int getRunningImports() {
        return runningImports.get();
    }

    // Se ejecuta en un hilo del pool, no en el hilo de la peticion HTTP
    private void run(int id, String fileName, Path file) {
        runningImports.incrementAndGet();
        tasks.put(id, new ImportTask(id, fileName, "RUNNING", 0, List.of()));
        try {
            // TODO: llamar aqui al importador transaccional de la Parte 1 (Guille).
            // De momento solo se comprueba que el fichero es una lista JSON y se cuentan los registros.
            JsonNode root = mapper.readTree(file.toFile());
            if (root.isArray()) {
                tasks.put(id, new ImportTask(id, fileName, "COMPLETED", root.size(), List.of()));
            } else {
                tasks.put(id, new ImportTask(id, fileName, "FAILED", 0, List.of("El fichero debe contener una lista JSON")));
            }
        } catch (Exception e) {
            tasks.put(id, new ImportTask(id, fileName, "FAILED", 0, List.of("No se puede leer el JSON: " + e.getMessage())));
        } finally {
            runningImports.decrementAndGet();
        }
    }
}
