# Estrategia de concurrencia

**Responsable:** Marcos Gómez (Parte 2 · Programación de Servicios y Procesos)
**Código:** `ExecutorConfig`, `ImportTaskService`, `ImportTask`, `ImportController`, `VulnerabilityService`, entidad `Vulnerability` (`@Version`)
**Pruebas:** `SharedCounterTest` y capturas en [`docs/evidencias/parte2`](../evidencias/parte2)

El enunciado pide dos cosas: (1) ejecutar en segundo plano, con `ExecutorService`, las tareas pesadas
como la importación JSON, y (2) proteger y documentar al menos un recurso compartido frente a condiciones
de carrera. El backend cubre las dos y además protege la vulnerabilidad cuando dos usuarios la modifican
a la vez.

## 1. Por qué hay concurrencia en el backend

Spring Boot usa un Tomcat embebido que atiende **cada petición HTTP en un hilo distinto** de su pool
(por defecto hasta 200). Por tanto, dos usuarios que llaman a la API a la vez ejecutan el mismo código
del servicio **en paralelo**. Todo objeto que comparten (un mapa, un contador, una fila de la base de datos)
es un recurso compartido y puede sufrir condiciones de carrera.

A eso se suman los hilos propios que crea la importación en segundo plano.

## 2. Importación JSON en segundo plano

### 2.1 Esquema de funcionamiento

```mermaid
sequenceDiagram
    actor U as Analista / Admin
    participant H as Hilo HTTP (Tomcat)
    participant S as ImportTaskService
    participant P as Pool (ExecutorService)
    participant I as VulnerabilityImportService
    participant DB as PostgreSQL

    U->>H: POST /api/import {"fileName": "vulnerabilities.json"}
    H->>S: launch(fileName)
    S->>S: valida el nombre (sin "..", termina en .json) y que exista en data/
    S->>S: id = nextId.getAndIncrement()<br/>tasks.put(id, PENDING)
    S->>P: submit(() -> run(...))
    S-->>H: tarea PENDING
    H-->>U: 202 Accepted {"id": 1, "status": "PENDING"}
    Note over H,U: La peticion termina aqui:<br/>el usuario no espera a la importacion

    P->>S: run(...) en un hilo del pool
    S->>S: runningImports.incrementAndGet()<br/>tasks.put(id, RUNNING)
    S->>I: importFile(file, usuario)
    I->>DB: INSERT ... (una sola transaccion)
    alt todos los registros validos
        DB-->>I: COMMIT
        S->>S: tasks.put(id, COMPLETED)
    else algun registro invalido
        DB-->>I: ROLLBACK (no se guarda ninguno)
        S->>S: tasks.put(id, FAILED + informe de errores)
    end
    S->>S: runningImports.decrementAndGet()
    S->>DB: guarda import_job (fuera de la transaccion)

    U->>H: GET /api/import/1
    H->>S: find(1)
    S-->>U: 200 {"status": "COMPLETED", "totalRecords": 22}
```

### 2.2 Decisiones y su justificación

| Decisión | Por qué |
|---|---|
| **`Executors.newFixedThreadPool(IMPORT_THREADS)`** declarado como `@Bean` en `ExecutorConfig` | Un pool **fijo** limita cuántas importaciones corren a la vez (por defecto 2, configurable en `.env`). Si llegan más, esperan en la cola del pool en lugar de crear hilos sin límite y saturar la CPU y las conexiones a la base de datos. Al ser un bean, se inyecta donde haga falta y Spring lo apaga con `shutdown()` al parar la aplicación (`destroyMethod`). |
| **202 Accepted** y consulta posterior con `GET /api/import/{id}` | Es el patrón estándar para tareas largas: la petición responde al momento y el cliente consulta el estado. Así no se bloquea un hilo de Tomcat durante toda la importación ni salta un *timeout* en el cliente. |
| **El usuario se lee en el hilo de la petición** y se pasa como parámetro a `run(...)` | Spring Security guarda el usuario autenticado en un `ThreadLocal` del hilo HTTP. El hilo del pool **no lo hereda**, así que si se leyera allí siempre saldría vacío. |
| **El registro `import_job` se guarda fuera de la transacción** de la importación | Si la importación hace rollback, el registro de que se intentó (con su informe de errores) se conserva igualmente. |
| **Rutas de fichero restringidas a `data/`** | Se rechaza cualquier nombre con `..` o que no acabe en `.json` (400), para que nadie pueda pedir que se lea un fichero cualquiera del servidor. |

## 3. Recursos compartidos y cómo se protegen

El servicio `ImportTaskService` es un *singleton* de Spring: **un solo objeto para todas las peticiones**.
Sus atributos los leen y escriben a la vez los hilos de Tomcat (al lanzar y consultar importaciones) y los
hilos del pool (al ejecutarlas).

| Recurso compartido | Quién lo usa a la vez | Mecanismo | Qué pasaría sin protección |
|---|---|---|---|
| `tasks` (mapa id → estado de la tarea) | Hilos HTTP lo leen y escriben (`launch`, `find`); hilos del pool lo escriben (`run`) | `ConcurrentHashMap` (`java.util.concurrent`) | Un `HashMap` normal no es seguro entre hilos: dos `put` simultáneos pueden perder una entrada o corromper la estructura interna. |
| `nextId` (siguiente id de tarea) | Hilos HTTP en `launch` | `AtomicInteger.getAndIncrement()` | Con `int` y `nextId++`, dos peticiones simultáneas podrían leer el mismo valor y recibir **el mismo id**, pisándose la una a la otra en el mapa. |
| `runningImports` (importaciones en curso) | Hilos del pool en `run` | `AtomicInteger.incrementAndGet()` / `decrementAndGet()` | El contador acabaría con un valor falso. Se demuestra en la prueba del apartado 5.1. |
| Cada `ImportTask` | Lo escribe el pool y lo leen los hilos HTTP | Es un **`record` inmutable**: no se modifica, se sustituye por uno nuevo con `tasks.put(...)` | Si fuera un objeto con *setters*, un hilo HTTP podría leerlo a medio actualizar (por ejemplo `COMPLETED` pero con `totalRecords = 0`). |

### ¿Por qué variables atómicas y no `synchronized` o `ReentrantLock`?

Las tres opciones que cita el enunciado evitan la condición de carrera. Para un contador se eligió la
variable atómica porque:

- **Es la herramienta justa para el problema:** `incrementAndGet()` hace leer-sumar-escribir como una sola
  operación indivisible (por debajo usa la instrucción CAS, *compare-and-swap*, del procesador).
- **No bloquea:** ningún hilo se queda dormido esperando un cerrojo, mientras que con `synchronized` o
  `ReentrantLock` los demás hilos esperarían su turno.
- **Menos código y menos riesgo:** con un `ReentrantLock` hay que acordarse de hacer `unlock()` en un
  `finally`; si se olvida, el cerrojo se queda cogido para siempre.

`synchronized` o `ReentrantLock` serían la opción adecuada si hubiera que proteger **varias** operaciones
seguidas que deban ocurrir juntas (por ejemplo, leer un valor, decidir y escribir otro). Aquí cada recurso
se modifica con una sola operación, así que no hace falta.

## 4. Dos usuarios modificando la misma vulnerabilidad: bloqueo optimista (`@Version`)

### 4.1 El problema (actualización perdida)

Dos analistas abren la misma vulnerabilidad en `OPEN`. Los dos la pasan a `PENDING_REMEDIATION` asignándola
a personas distintas. Sin protección, los dos leen `OPEN`, los dos validan la transición y el segundo
`UPDATE` **sobrescribe** al primero sin que nadie se entere. Además quedarían dos entradas en el historial
como si la vulnerabilidad hubiera pasado dos veces de `OPEN` a `PENDING_REMEDIATION`.

### 4.2 La solución

La tabla `vulnerability` tiene una columna `version` y la entidad la marca con `@Version` (JPA).
Hibernate la usa así en cada modificación:

```sql
UPDATE vulnerability SET status = ?, assignee_id = ?, version = version + 1
WHERE id = ? AND version = ?   -- la version que se leyo al cargarla
```

Si otra transacción ya la modificó, la versión ha cambiado, el `UPDATE` afecta a **0 filas** e Hibernate lanza
`OptimisticLockingFailureException`. `GlobalExceptionHandler` la convierte en **409 `CONCURRENT_UPDATE`**
("Otro usuario ha modificado este registro a la vez; vuelve a cargarlo e intentalo de nuevo") y la transacción
hace rollback, así que tampoco se guarda el comentario del historial.

```mermaid
sequenceDiagram
    actor A as Analista A
    actor B as Analista B
    participant API as VulnerabilityService
    participant DB as PostgreSQL

    A->>API: PATCH /3/status (PENDING_REMEDIATION)
    B->>API: PATCH /3/status (PENDING_REMEDIATION)
    API->>DB: SELECT ... id=3  (A lee OPEN, version 0)
    API->>DB: SELECT ... id=3  (B lee OPEN, version 0)
    API->>DB: UPDATE ... WHERE id=3 AND version=0  (A)
    DB-->>API: 1 fila -> version 1, COMMIT
    API-->>A: 200 OK
    API->>DB: UPDATE ... WHERE id=3 AND version=0  (B)
    DB-->>API: 0 filas
    API-->>B: 409 CONCURRENT_UPDATE (rollback)
```

En el servicio se llama a `saveAndFlush` para que el `UPDATE` (y por tanto la comprobación de la versión)
se ejecute en ese momento y el error se gestione dentro del propio método.

### 4.3 ¿Por qué optimista y no pesimista?

El bloqueo pesimista (`SELECT ... FOR UPDATE`) bloquea la fila desde que se lee hasta el final de la
transacción, de modo que el resto de peticiones esperan. El optimista no bloquea a nadie y solo actúa
**si de verdad hay choque**. En un gestor de vulnerabilidades los choques son raros (dos personas
editando exactamente la misma vulnerabilidad en el mismo instante), así que el optimista es más
eficiente y más sencillo: no hay esperas ni riesgo de interbloqueos.

## 5. Pruebas

### 5.1 Contador compartido con y sin protección (`SharedCounterTest`)

8 hilos de un `ExecutorService` suman 1 al mismo contador 100.000 veces cada uno (resultado esperado: 800.000).

| Contador | Resultado obtenido | Pérdidas |
|---|---|---|
| `int` sin protección (`contador++`) | 219.278 (en otra ejecución, 237.517) | ~580.000 sumas perdidas |
| `AtomicInteger` (`incrementAndGet()`) | **800.000** (siempre) | 0 |

`contador++` no es una sola operación sino tres (leer, sumar, escribir). Cuando dos hilos leen el mismo valor
a la vez, los dos escriben el mismo resultado y una suma se pierde. El resultado del `int` cambia en cada
ejecución, que es lo típico de una condición de carrera. La prueba solo comprueba (`assertEquals`) el
`AtomicInteger`, porque el valor del `int` no es predecible.

Captura: [`06-concurrencia-atomicinteger.png`](../evidencias/parte2/06-concurrencia-atomicinteger.png).

### 5.2 Diez cambios de estado simultáneos sobre la misma vulnerabilidad

Prueba manual (11/12/2026) contra PostgreSQL 16: se lanzan **a la vez** 10 peticiones
`PATCH /api/vulnerabilities/3/status` que intentan pasarla de `OPEN` a `PENDING_REMEDIATION`.

| Respuesta | Nº de peticiones | Explicación |
|---|---|---|
| **200 OK** | 1 | La primera que llega a hacer el `UPDATE` |
| **409 `CONCURRENT_UPDATE`** | 1 | Leyó la versión 0 a la vez que la ganadora; `@Version` rechaza su `UPDATE` |
| **409 `CONFLICT`** | 8 | Leyeron la vulnerabilidad cuando ya estaba en `PENDING_REMEDIATION`, y esa transición no está permitida |

Resultado en la base de datos: `version = 1` y **un único** registro en `remediation_comment`. Sin `@Version`
podría haber más de un cambio guardado y el responsable final dependería de cuál escribió el último.

### 5.3 Importación en segundo plano

Capturas [`03-importacion-202-completada.png`](../evidencias/parte2/03-importacion-202-completada.png) y
[`04-importacion-fallida.png`](../evidencias/parte2/04-importacion-fallida.png): `POST /api/import` responde
202 con la tarea en `PENDING`/`RUNNING`, y al consultarla después aparece `COMPLETED` o `FAILED` con su informe.
