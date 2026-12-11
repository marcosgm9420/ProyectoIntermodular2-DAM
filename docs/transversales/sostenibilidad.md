# Sostenibilidad aplicada al sistema productivo · Borrador (hito de diciembre)

**Responsable del borrador:** Marcos Gómez
**Estado:** estructura y primeras ideas. Las mediciones se harán en la fase final (enero).

## 1. Objetivo del apartado

Analizar el impacto de VulnFollowUp en tres dimensiones (**social, económica y ambiental**) y relacionarlo
con los Objetivos de Desarrollo Sostenible (ODS) de la Agenda 2030. Se tratan cuatro ODS: dos por lo que
el producto aporta a las organizaciones (8 y 16), uno por la infraestructura digital que mejora (9) y uno
por el consumo de recursos del propio software (12).

## 2. Qué problema resuelve el proyecto

Muchas pymes siguen sus vulnerabilidades en hojas de cálculo o correos: se pierden, no tienen responsable
ni fecha y nadie sabe cuáles son críticas. VulnFollowUp centraliza ese seguimiento con un ciclo de vida
claro (`OPEN → PENDING_REMEDIATION → RESOLVED → CLOSED`), una valoración CVSS normalizada y un historial
de quién hizo cada cambio.

## 3. Relación con los ODS

| ODS | Meta relacionada | Cómo contribuye VulnFollowUp | Evidencia en el proyecto |
|---|---|---|---|
| **8 · Trabajo decente y crecimiento económico** | 8.2 (productividad mediante tecnología e innovación) | Automatiza el seguimiento que hoy se hace a mano: importación masiva desde JSON, filtros por severidad y responsable, panel con totales. Menos horas en tareas repetitivas y menos incidentes que paran la actividad de la empresa. | Importación en segundo plano (`POST /api/import`), `GET /api/dashboard` |
| **9 · Industria, innovación e infraestructura** | 9.1 (infraestructuras fiables y resilientes) y 9.c (acceso a las TIC) | Ayuda a mantener seguros los activos TIC (servidores, API, bases de datos) y a vigilar a los proveedores TIC críticos, de los que depende la continuidad del negocio. | Tablas `asset` e `ict_provider`, regla de proveedor en riesgo |
| **12 · Producción y consumo responsables** | 12.2 (uso eficiente de los recursos) y 12.5 (reducir residuos) | Software que consume poco: se ejecuta en un solo proceso sin servidor de aplicaciones aparte, con un número limitado de hilos y sin librerías innecesarias. Alargar la vida de los equipos parcheando en vez de sustituirlos reduce residuos electrónicos. | Pool fijo de 2 hilos (`IMPORT_THREADS`), cliente Android sin librerías de red externas, filtros resueltos en SQL |
| **16 · Paz, justicia e instituciones sólidas** | 16.6 (instituciones eficaces, responsables y transparentes) y 16.10 (acceso a la información y protección de libertades) | Trazabilidad completa: cada cambio de estado queda registrado con autor, fecha y motivo. Protege los datos de las personas: contraseñas con BCrypt, acceso por roles y comunicaciones cifradas con HTTPS. Ayuda a cumplir obligaciones legales de seguridad (RGPD, NIS2). | `remediation_comment`, `audit_log`, RBAC (ADMIN / ANALYST / VIEWER), HTTPS obligatorio |

## 4. Impacto por dimensiones (borrador)

### 4.1 Ambiental
- **Consumo de cómputo bajo:** Spring Boot con Tomcat embebido en un único proceso; las tareas pesadas
  van a un pool de tamaño fijo, así que no se disparan hilos ni CPU.
- **Menos datos transferidos:** los filtros se resuelven en la base de datos (DAO JDBC sobre la vista
  `v_vulnerability_current`) y la API devuelve solo lo pedido, en JSON.
- **Clientes ligeros:** la app Android no añade librerías de red y el cliente web se compila con Vite
  (solo el código que se usa).

### 4.2 Social
- Protege datos personales y de negocio frente a ataques.
- Los roles evitan que cada persona vea o cambie más de lo que necesita.
- La interfaz está en español y el código y la API en inglés, para facilitar que otros equipos lo reutilicen.

### 4.3 Económica
- Reduce el coste de los incidentes de seguridad al priorizar por severidad CVSS.
- Se basa en tecnologías libres y gratuitas (Java, Spring Boot, PostgreSQL, Android, React): sin coste de licencias.

## 5. Mediciones previstas para la fase final

Estas mediciones **todavía no se han hecho**. Se plantea cómo hacerlas para poder comparar en enero.

| Indicador | Cómo se medirá | Herramienta |
|---|---|---|
| Tiempo de respuesta medio de `GET /api/vulnerabilities` con 1.000 registros | 100 peticiones seguidas y media | Postman Collection Runner (columna de tiempos) |
| Duración y uso de CPU de una importación de 20, 200 y 2.000 registros | Marca de tiempo al empezar y al acabar la tarea; CPU del proceso Java | Registro de la tarea (`import_job.started_at` / `finished_at`) y Monitor de recursos de Windows |
| Memoria del backend en reposo y bajo carga | Memoria del proceso `java` | Monitor de recursos / VisualVM |
| Tamaño de las respuestas JSON | Bytes por respuesta | Postman (*Response size*) |
| Tamaño de la app Android y del cliente web | Tamaño del `.apk` y de `web/dist` | Explorador de archivos |
| Estimación de energía consumida | Tiempo de CPU × consumo medio del equipo (aproximación) | Cálculo propio a partir de las medidas anteriores |

## 6. Pendiente para la versión final

- Hacer las mediciones del apartado 5 y comparar al menos una mejora (por ejemplo, paginación del listado).
- Añadir una tabla de "buenas prácticas de software sostenible" aplicadas, con su efecto medido.
- Revisar las metas de los ODS citadas con la documentación oficial de la ONU.
