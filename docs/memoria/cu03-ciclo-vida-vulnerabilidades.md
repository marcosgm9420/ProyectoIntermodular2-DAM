# CU-03 · Ciclo de vida de una vulnerabilidad

**Responsable:** Marcos Gómez (Parte 2 · Servicios y procesos)
**Diagrama de flujo:** [`docs/diagramas/cu03_flujo.png`](../diagramas/cu03_flujo.png)
**Código:** `VulnerabilityController`, `VulnerabilityService`, `CvssValidator`, `VulnerabilityQueryDao`

## 1. Descripción

Cubre todo lo que le ocurre a una vulnerabilidad desde que se registra hasta que se cierra:
alta, consulta con filtros, valoración CVSS y cambios de estado. Es el caso de uso central
del sistema, porque el resto (activos, proveedores, importación) existe para alimentarlo.

## 2. Actores

| Actor | Qué puede hacer en este caso de uso | Dónde se comprueba |
|---|---|---|
| **ANALYST** | Consultar, dar de alta, valorar (CVSS) y cambiar el estado | `SecurityConfig`: `/api/**` con métodos de escritura → `hasAnyRole("ADMIN","ANALYST")` |
| **ADMIN** | Lo mismo que el analista | Igual que el anterior |
| **VIEWER** | Solo consultar (GET) | `SecurityConfig`: `GET /api/**` → `hasAnyRole("ADMIN","ANALYST","VIEWER")`; cualquier escritura → **403** |
| Sistema (base de datos) | Rechaza lo que se salte las restricciones del esquema (`chk_vuln_status`, `chk_vuln_assignee`, `chk_cvss_severity_score`…) | `database/schema.sql` |

Los permisos se comprueban **en el servidor**, no en el cliente: aunque una app escondiera un botón,
la API rechazaría igualmente la petición de un VIEWER.

## 3. Precondiciones

1. El usuario ha iniciado sesión (`POST /api/auth/login`) y envía su token JWT en la cabecera
   `Authorization: Bearer …`. Sin token → **401**.
2. Para el alta: existen los activos afectados (`asset`).
3. Para valorar o cambiar el estado: existe la vulnerabilidad (si no → **404**).

## 4. Estados y transiciones permitidas

```
OPEN ──► PENDING_REMEDIATION ──► RESOLVED ──► CLOSED
  ◄──────────┘          ◄─────────────┘
```

| Desde | Puede pasar a | Por qué |
|---|---|---|
| `OPEN` | `PENDING_REMEDIATION` | Se asigna a alguien para remediarla |
| `PENDING_REMEDIATION` | `RESOLVED`, `OPEN` | Se aplica la solución, o se devuelve a abierta (p. ej. se desasigna) |
| `RESOLVED` | `CLOSED`, `PENDING_REMEDIATION` | Se verifica y cierra, o se reabre si la solución no funcionó |
| `CLOSED` | — | Estado final: una vulnerabilidad cerrada no se reabre (se crearía otra) |

Se implementa con un mapa `ALLOWED` en `VulnerabilityService`. Se eligió un mapa y no una cadena de
`if` porque las reglas quedan en un solo sitio y se leen como la tabla de arriba; añadir un estado
nuevo es añadir una línea.

## 5. Flujo principal

### 5.1 Alta (`POST /api/vulnerabilities`)

1. El analista envía código (`VFU-0001`), CVE opcional, título, descripción, fecha de descubrimiento,
   fecha objetivo opcional e identificadores de los activos afectados.
2. Spring valida el DTO `VulnerabilityRequest` con Bean Validation (`@NotBlank`, `@Pattern`, `@PastOrPresent`, `@NotEmpty`).
3. El servicio comprueba que el código y el CVE no existan y que la fecha objetivo no sea anterior a la de descubrimiento.
4. Se buscan los activos, se guarda la vulnerabilidad **siempre en `OPEN`** y con `created_by` = usuario autenticado.
5. Respuesta **201 Created** con la vulnerabilidad.

### 5.2 Consulta (`GET /api/vulnerabilities` y `GET /api/vulnerabilities/{id}`)

1. Cualquier rol autenticado puede filtrar por `status`, `severity`, `assetId`, `assigneeId`,
   `minScore`, `maxScore` y ordenar con `sort`.
2. El listado lo resuelve el **DAO JDBC** (`VulnerabilityQueryDao`) con una consulta SQL sobre la
   vista `v_vulnerability_current`, que ya une cada vulnerabilidad con su valoración vigente.
   Se usa JDBC aquí porque los filtros son opcionales y combinables: una consulta con parámetros
   nombrados es más clara y eficiente que componerla con JPA.
3. Respuesta **200 OK**.

### 5.3 Valoración CVSS (`POST /api/vulnerabilities/{id}/assessment`)

1. El analista envía versión (`3.1` o `4.0`), vector, puntuación base y severidad.
2. `CvssValidator` comprueba la **coherencia** entre los cuatro datos. Es el mismo validador que usa la
   importación JSON, para que una valoración se acepte o se rechace igual venga de la API o de un fichero
   (además, la puntuación solo puede tener un decimal, porque la columna es `NUMERIC(3,1)`):
   - el vector empieza por `CVSS:<versión>/`;
   - la puntuación está entre 0.0 y 10.0;
   - la severidad es la que corresponde a la puntuación (escala oficial de CVSS):

     | Puntuación | Severidad |
     |---|---|
     | 0.0 | NONE |
     | 0.1 – 3.9 | LOW |
     | 4.0 – 6.9 | MEDIUM |
     | 7.0 – 8.9 | HIGH |
     | 9.0 – 10.0 | CRITICAL |
3. La valoración vigente anterior pasa a `is_current = false` (queda como histórico) y se guarda la nueva como vigente.
   Primero se desmarca y se guarda la anterior (`saveAndFlush`) porque el índice único `ux_cvss_current`
   solo permite **una** valoración vigente por vulnerabilidad.
4. Respuesta **201 Created** con la vulnerabilidad y su nueva valoración.

### 5.4 Cambio de estado (`PATCH /api/vulnerabilities/{id}/status`)

1. El analista envía el nuevo estado, el responsable (`assigneeId`, obligatorio si sale de `OPEN`) y un comentario.
2. El servicio comprueba que la transición está en el mapa `ALLOWED`.
3. Se actualiza el estado y se añade un registro en `remediation_comment` con `status_from`, `status_to`,
   autor y comentario: así queda el **historial completo** de quién cambió qué y por qué.
4. `saveAndFlush` hace el `UPDATE` en ese momento; Hibernate añade `WHERE version = ?` gracias a
   `@Version` (ver el apartado de concurrencia).
5. Respuesta **200 OK** con la vulnerabilidad actualizada.

## 6. Flujos alternativos y errores

Todas las respuestas de error tienen el formato común `{ "code", "message", "details" }`
(`GlobalExceptionHandler`), así los clientes web y Android las tratan igual.

| Situación | Respuesta | Ejemplo de `message` |
|---|---|---|
| Sin token o token caducado | **401** `UNAUTHORIZED` | "Hace falta iniciar sesion (token ausente, no valido o caducado)" |
| VIEWER intenta escribir | **403** `FORBIDDEN` | "Tu rol no tiene permiso para esta operacion" |
| Campos inválidos (código mal formado, título vacío, sin activos, estado inexistente, nota > 10) | **400** `VALIDATION_ERROR` | `details: ["code: debe tener el formato VFU-0001", …]` |
| Fecha objetivo anterior a la de descubrimiento | **400** | "La fecha objetivo no puede ser anterior a la de descubrimiento" |
| CVSS incoherente | **400** | "cvss.severity LOW no corresponde a la nota 9.8 (deberia ser CRITICAL)" |
| Salir de `OPEN` sin responsable | **400** | "Para pasar a PENDING_REMEDIATION hay que indicar assigneeId" |
| Vulnerabilidad, activo o usuario inexistente | **404** `NOT_FOUND` | "No existe la vulnerabilidad 999" |
| Código o CVE duplicado | **409** `CONFLICT` | "Ya existe una vulnerabilidad con el codigo VFU-1001" |
| Transición no permitida (p. ej. `OPEN → CLOSED`, o desde `CLOSED`) | **409** `CONFLICT` | "No se puede pasar de OPEN a CLOSED" |
| Otro usuario modificó la vulnerabilidad a la vez | **409** `CONCURRENT_UPDATE` | "Otro usuario ha modificado este registro a la vez…" |

Se usa **409** (y no 400) para los choques con el estado actual porque la petición es correcta en
sí misma; lo que falla es que no encaja con cómo está ahora el recurso.

## 7. Postcondiciones

- **Alta:** existe una vulnerabilidad nueva en `OPEN`, asociada a sus activos (`vulnerability_asset`).
- **Valoración:** hay exactamente una valoración vigente; las anteriores quedan como histórico.
- **Cambio de estado:** la vulnerabilidad está en el nuevo estado, su `version` ha aumentado en 1 y
  hay un registro más en `remediation_comment`.
- **Si algo falla:** no se guarda nada. Todos los métodos del servicio son `@Transactional`, así que
  un error a mitad deshace los cambios (rollback).

## 8. Comprobación

- Colección de Postman (`backend/tests/`), carpeta **4. Vulnerabilidades**: alta (201), datos inválidos (400),
  filtros (200), detalle (200), inexistente (404), CVSS correcta (201) e incoherente (400),
  cambio de estado (200) y salto no permitido (409).
- Prueba manual del 10/12/2026 contra PostgreSQL 16: el ciclo completo `OPEN → PENDING_REMEDIATION → RESOLVED → CLOSED`
  dejó 3 registros en `remediation_comment` y `version` pasó de 0 a 3; el intento `CLOSED → OPEN` devolvió 409.
