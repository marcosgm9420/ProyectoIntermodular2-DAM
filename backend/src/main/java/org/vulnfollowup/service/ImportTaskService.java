package org.vulnfollowup.service;

import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.vulnfollowup.entity.ImportJob;
import org.vulnfollowup.entity.ImportStatus;
import org.vulnfollowup.exception.ImportException;
import org.vulnfollowup.exception.NotFoundException;
import org.vulnfollowup.repository.ImportJobRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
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

    // Si no hay usuario autenticado (por ejemplo una carga interna) se registra a nombre de admin
    private static final String DEFAULT_USER = "admin";

    private final ExecutorService importExecutor;
    private final VulnerabilityImportService importService;
    private final ImportJobRepository importJobRepository;
    private final Path dataDir;
    private final ObjectMapper mapper = new ObjectMapper();

    private final Map<Integer, ImportTask> tasks = new ConcurrentHashMap<>();
    private final AtomicInteger nextId = new AtomicInteger(1);
    private final AtomicInteger runningImports = new AtomicInteger(0);

    public ImportTaskService(ExecutorService importExecutor, VulnerabilityImportService importService,
                             ImportJobRepository importJobRepository, @Value("${app.import.data-dir}") String dataDir) {
        this.importExecutor = importExecutor;
        this.importService = importService;
        this.importJobRepository = importJobRepository;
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

        // El usuario se lee aqui, en el hilo de la peticion: el hilo del pool no tiene el contexto de seguridad
        String username = currentUsername();
        importExecutor.submit(() -> run(id, fileName, file, username));
        return task;
    }

    private static String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName()))
                ? auth.getName() : DEFAULT_USER;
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
    private void run(int id, String fileName, Path file, String username) {
        runningImports.incrementAndGet();
        tasks.put(id, new ImportTask(id, fileName, "RUNNING", 0, List.of()));
        ImportJob job = new ImportJob();
        job.setFileName(fileName);
        try {
            // Importador transaccional (Parte 1): o se guardan todos los registros o ninguno
            ImportResult result = importService.importFile(file, username);
            tasks.put(id, new ImportTask(id, fileName, "COMPLETED", result.totalRecords(), List.of()));
            job.setStatus(ImportStatus.COMPLETED);
            job.setTotalRecords(result.totalRecords());
            job.setImportedRecords(result.importedRecords());
        } catch (ImportException e) {
            // Errores de validacion: se ha hecho rollback y no se ha guardado nada
            tasks.put(id, new ImportTask(id, fileName, "FAILED", e.getTotalRecords(), e.getErrors()));
            job.setStatus(ImportStatus.FAILED);
            job.setTotalRecords(e.getTotalRecords());
            job.setErrorCount(e.getErrors().size());
            job.setErrorReport(mapper.writeValueAsString(e.getErrors()));
        } catch (Exception e) {
            // Fallo al guardar (por ejemplo una restriccion de la BD): tambien hay rollback
            List<String> errors = List.of("Error al guardar en la base de datos: " + e.getMessage());
            tasks.put(id, new ImportTask(id, fileName, "FAILED", 0, errors));
            job.setStatus(ImportStatus.FAILED);
            job.setErrorCount(1);
            job.setErrorReport(mapper.writeValueAsString(errors));
        } finally {
            runningImports.decrementAndGet();
            // Se guarda fuera de la transaccion de la importacion, asi queda registro aunque haya rollback
            job.setFinishedAt(LocalDateTime.now());
            try {
                importJobRepository.save(job);
            } catch (Exception e) {
                System.err.println("No se pudo guardar el registro de la importacion " + id + ": " + e.getMessage());
            }
        }
    }
}
