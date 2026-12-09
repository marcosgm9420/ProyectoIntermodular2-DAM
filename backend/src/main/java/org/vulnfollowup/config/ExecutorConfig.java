package org.vulnfollowup.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pool de hilos para las tareas pesadas (importacion JSON).
 * Es un pool fijo: como mucho IMPORT_THREADS importaciones a la vez;
 * si llegan mas, esperan en la cola del pool en lugar de crear hilos sin limite.
 */
@Configuration
public class ExecutorConfig {

    // destroyMethod: al parar Spring se llama a shutdown() y el pool termina limpio
    @Bean(destroyMethod = "shutdown")
    public ExecutorService importExecutor(@Value("${app.import.threads}") int threads) {
        return Executors.newFixedThreadPool(threads);
    }
}
