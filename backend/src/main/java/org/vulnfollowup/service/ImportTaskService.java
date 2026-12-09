package org.vulnfollowup.service;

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
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lanza las importaciones JSON en segundo plano y guarda su estado.
 *
 * Recursos compartidos entre hilos y como se protegen:
 *  - tasks:            ConcurrentHashMap -> varios hilos meten y leen tareas sin corromper el mapa.
 *  - nextId:           AtomicLong        -> dos peticiones a la vez nunca reciben el mismo id.
 *  - runningImports:   AtomicInteger     -> contador de importaciones en curso; lo suben y bajan
 *                                           los hilos del pool sin perder ninguna actualizacion.
 */
@Service
public class ImportTaskService {

    private final ExecutorService importExecutor;
    private final JsonImporter importer;
    private final Path dataDir;

    private final Map<Long, ImportTask> tasks = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final AtomicInteger runningImports = new AtomicInteger(0);

    public ImportTaskService(ExecutorService importExecutor,
                             JsonImporter importer,
                             @Value("${app.import.data-dir}") String dataDir) {
        this.importExecutor = importExecutor;
        this.importer = importer;
        this.dataDir = Path.of(dataDir);
    }

    /** Crea la tarea, la manda al pool y vuelve enseguida (no espera a que termine). */
    public ImportTask launch(String fileName) {
        Path file = resolveFile(fileName);

        ImportTask task = new ImportTask(nextId.getAndIncrement(), fileName);
        tasks.put(task.getId(), task);

        importExecutor.submit(() -> run(task, file));
        return task;
    }

    public ImportTask find(long id) {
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
    private void run(ImportTask task, Path file) {
        runningImports.incrementAndGet();
        task.markRunning();
        try {
            task.finish(importer.importFile(file));
        } catch (Exception e) {
            task.finish(new JsonImporter.ImportResult(0, 0, List.of("Error inesperado: " + e.getMessage())));
        } finally {
            runningImports.decrementAndGet();
        }
    }

    // Solo se aceptan ficheros .json que esten dentro de la carpeta data/
    private Path resolveFile(String fileName) {
        if (fileName == null || !fileName.matches("[A-Za-z0-9_.-]+\\.json")) {
            throw new IllegalArgumentException("Nombre de fichero no valido: " + fileName);
        }
        Path file = dataDir.resolve(fileName);
        if (!Files.exists(file)) {
            throw new NotFoundException("No existe el fichero " + fileName + " en la carpeta de datos");
        }
        return file;
    }
}
