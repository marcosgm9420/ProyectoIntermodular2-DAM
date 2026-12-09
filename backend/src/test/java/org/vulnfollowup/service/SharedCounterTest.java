package org.vulnfollowup.service;

import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Demuestra por que el contador de importaciones (runningImports en ImportTaskService)
 * es un AtomicInteger y no un int normal.
 *
 * 8 hilos suman 1 a la vez, 100.000 veces cada uno. Deberia dar 800.000.
 *  - Con int: "contador++" son tres pasos (leer, sumar, escribir). Si dos hilos leen
 *    el mismo valor a la vez, uno pisa al otro y se pierden sumas (condicion de carrera).
 *  - Con AtomicInteger: incrementAndGet() hace los tres pasos de forma atomica,
 *    asi que nunca se pierde ninguna suma.
 */
class SharedCounterTest {

    private static final int THREADS = 8;
    private static final int INCREMENTS = 100_000;
    private static final int EXPECTED = THREADS * INCREMENTS;

    private int unsafeCounter = 0;                               // SIN proteccion
    private final AtomicInteger safeCounter = new AtomicInteger(); // CON proteccion

    @Test
    void sinProteccionSePierdenSumas_conAtomicIntegerNo() throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);

        for (int t = 0; t < THREADS; t++) {
            pool.submit(() -> {
                for (int i = 0; i < INCREMENTS; i++) {
                    unsafeCounter++;
                    safeCounter.incrementAndGet();
                }
            });
        }
        pool.shutdown();
        pool.awaitTermination(30, TimeUnit.SECONDS);

        System.out.println("Esperado:            " + EXPECTED);
        System.out.println("int sin proteccion:  " + unsafeCounter + "  (perdidas: " + (EXPECTED - unsafeCounter) + ")");
        System.out.println("AtomicInteger:       " + safeCounter.get());

        // El int normalmente da menos de lo esperado, pero no siempre (depende de como
        // reparta el sistema los hilos), asi que solo se comprueba el AtomicInteger.
        assertEquals(EXPECTED, safeCounter.get());
    }
}
