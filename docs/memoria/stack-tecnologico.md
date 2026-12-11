# Stack tecnológico, versiones e infraestructura

Ficha del entorno exacto sobre el que se ha desarrollado y probado el hito, para que cualquiera pueda
reproducirlo. Las versiones se han sacado del propio proyecto (`pom.xml`, `mvn dependency:list`,
`build.gradle.kts`, `package-lock.json`) y de las herramientas instaladas, el 11/12/2026.

## 1. Lenguaje, runtime y gestión de dependencias

| Elemento | Versión | Notas |
|---|---|---|
| JDK | **Java 21 LTS** (OpenJDK 21.0.13, build de Microsoft) | `<java.version>21</java.version>` en el `pom.xml`. Se eligió la LTS acordada por el equipo. |
| Gestor de dependencias del backend | **Maven 3.10.2** mediante *Maven Wrapper* (`mvnw` / `mvnw.cmd`) | El wrapper descarga la versión exacta: no hace falta tener Maven instalado. |
| Gestor del cliente Android | **Gradle 9.9.4** mediante *Gradle Wrapper* (`gradlew`) | Igual que el anterior: la versión queda fijada en `gradle/wrapper/gradle-wrapper.properties`. |
| Gestor del cliente web | **npm 11.17.0** con **Node.js 24.19.0** | Versiones exactas fijadas en `web/package-lock.json`. |

## 2. Framework y librerías del backend

| Módulo | Versión | Para qué se usa |
|---|---|---|
| **Spring Boot** | **4.2.0** (`spring-boot-starter-parent`) | Base de la aplicación y gestión de versiones de todas las librerías de abajo |
| Spring Web MVC (`spring-boot-starter-webmvc`) | Spring Framework 7.1.0 | API REST (`@RestController`) |
| Tomcat embebido | 11.0.27 | Servidor HTTPS dentro del propio `.jar` |
| Spring Data JPA (`spring-boot-starter-data-jpa`) | 4.2.0 | Repositorios (`JpaRepository`) |
| Hibernate ORM | 7.4.15.Final | Implementación de JPA; bloqueo optimista con `@Version` |
| JDBC (`NamedParameterJdbcTemplate`) | Spring Framework 7.1.0 | DAO de consultas con filtros combinados (`VulnerabilityQueryDao`) |
| Spring Security (`spring-boot-starter-security`) | 7.2.0 | Filtro JWT, control de acceso por roles (RBAC), `BCryptPasswordEncoder` |
| JWT | Implementación propia con `javax.crypto.Mac` (**HMAC-SHA256 / HS256**), sin librería externa | Firma y validación del token (`security/`) |
| Validation (`spring-boot-starter-validation`) | Hibernate Validator 9.1.6.Final | `@NotBlank`, `@Pattern`, `@DecimalMax`… en los DTO |
| Jackson | **3.1.8** (paquete `tools.jackson`) | JSON de la API y lectura de los ficheros de importación |
| Pruebas | JUnit 5 (vía `spring-boot-starter-*-test`) | `SharedCounterTest`, `VulnerabilityDtoValidationTest`… |

> Nota: el equipo acordó al principio "Spring Boot 3", pero el proyecto base se creó con la 4.2 y se
> mantuvo. Implica usar **Jackson 3**, cuyo paquete cambia de `com.fasterxml.jackson` a `tools.jackson`.

## 3. Persistencia y base de datos

| Elemento | Versión | Notas |
|---|---|---|
| Motor | **PostgreSQL 16** (probado con 16.15) | No se usa XAMPP, MySQL ni MariaDB. |
| Driver JDBC | `org.postgresql:postgresql` **42.7.14** | Lo gestiona Spring Boot |
| Scripts SQL | `database/schema.sql` (tablas, restricciones, vista e índices) y `database/data.sql` (roles, usuarios de prueba y datos iniciales) | Se ejecutan a mano en orden: primero `schema.sql`, después `data.sql` |
| Gestión del esquema por Hibernate | `ddl-auto: validate` | Hibernate **no** crea ni modifica tablas: solo comprueba al arrancar que las entidades coinciden con el esquema de los scripts. Así los scripts SQL son la única fuente de verdad. |

## 4. Infraestructura y despliegue local

| Elemento | Detalle |
|---|---|
| Tipo de despliegue | **Nativo**: el backend se ejecuta como un `.jar` de Spring Boot con **Tomcat embebido** (`mvnw spring-boot:run` o `java -jar`). No hace falta servidor de aplicaciones externo. |
| PostgreSQL | Instalación nativa (ver README). Para las pruebas de la Parte 2 se usó también un contenedor **Docker** (`postgres:16`, Docker 29.1.3) cargado con los mismos scripts; es opcional. |
| Puertos | **8443** backend (solo HTTPS; una petición HTTP a ese puerto recibe 400) · **5432** PostgreSQL · **5173** servidor de desarrollo de Vite (cliente web) |
| Certificado SSL | Autofirmado, formato **PKCS12**, generado con **`keytool`** (incluido en el JDK 21) por `backend/scripts/generate-cert.ps1` / `.sh`. RSA 2048, validez 365 días, SAN: `localhost`, `127.0.0.1` y `10.0.2.2` (el PC visto desde el emulador Android). |
| Secretos | En `backend/.env` (no se sube a Git). En el repositorio solo está la plantilla `backend/.env.example`. Tampoco se suben el `.p12` ni el `.crt`. |
| Sistema operativo de desarrollo | Windows 11 Pro |

## 5. Clientes y pruebas

| Elemento | Versión | Notas |
|---|---|---|
| **Cliente Android** | Kotlin (integrado en **AGP 9.5.3**; `kotlin-stdlib` 2.2.10) · `compileSdk` / `targetSdk` **37** (Android 17) · `minSdk` 26 (Android 8.0) | Vistas XML, `appcompat` 1.8.0, `material` 1.14.0. Red con `HttpsURLConnection` (sin librerías externas). |
| Android SDK | Platform 37, Build-Tools 36.0.0, Emulator 37.3.10 | Instalado con el asistente de Android Studio |
| IDE Android | Android Studio 2026.2.3 | |
| Dispositivo de prueba | Emulador "Medium Phone", API 37, imagen x86_64 | El backend se alcanza en `https://10.0.2.2:8443`. En API 37 la app necesita el permiso `ACCESS_LOCAL_NETWORK` para conectar con el PC. |
| **Cliente web** | **React 19.3.1** + **TypeScript 5.9.3** + **Vite 8.4.2** | |
| IDE backend | IntelliJ IDEA 2026.2.3 | |
| **Pruebas de la API** | **Postman 12.40.3** (colección v2.1 y entorno en `backend/tests/`) | Se ejecuta con el *Collection Runner* de Postman. **Newman no se ha usado** en este hito; la colección es compatible con `newman run ... --insecure`. |
| Pruebas unitarias | JUnit 5 con `./mvnw test` | |
