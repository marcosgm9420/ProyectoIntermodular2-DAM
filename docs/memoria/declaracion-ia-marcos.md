# Declaración de uso de IA · Marcos Gómez (Parte 2)

## Herramienta utilizada

- **Claude (Anthropic)**, a través de **Claude Code** (aplicación de escritorio), del 9 al 11 de diciembre de 2026.

## Para qué se ha usado

| Tarea | Uso de la IA | Mi papel |
|---|---|---|
| Planificación | Analizar el enunciado y el reparto del equipo y proponer el orden de trabajo de la Parte 2 | Elegir la Parte 2 con el equipo y decidir el orden y el alcance (mínimo exigido por el hito, código sencillo) |
| Código del backend (Parte 2) | Generar el código de HTTPS y configuración, formato de error, importación en segundo plano con `ExecutorService`, endpoints de vulnerabilidades, DTOs y pruebas | Indicar qué quería y cómo de sencillo, pedir simplificaciones, revisar el resultado y comprobarlo en mi ordenador |
| Integración con el equipo | Fusionar la rama de la Parte 1 y adaptar el código a Spring Boot 4 / Jackson 3 | Coordinar con Guillermo la integración en `main` |
| Cliente Android | Generar el esqueleto (login contra la API) y diagnosticar el permiso de red local de Android 17 | Instalar y configurar Android Studio y el SDK, aceptar sus licencias y probar la app |
| Pruebas | Generar la colección de Postman, ejecutar pruebas con `curl` y en el emulador, y hacer las capturas de evidencias | Revisar los resultados y ejecutar la colección en Postman |
| Documentación | Redactar el caso de uso CU-03, el apartado de concurrencia, la ficha de stack y el borrador de Sostenibilidad | Revisar los textos y comprobar que describen lo que hace el código |

## Cómo se ha controlado

- Todo el código se ha **compilado y probado** contra el backend real (PostgreSQL 16, HTTPS) antes de cada commit; las pruebas y sus resultados están en `docs/memoria/concurrencia.md` y `docs/evidencias/parte2/`.
- Los commits se han hecho a mi nombre a medida que se terminaba cada pieza, sin agrupar ni reescribir el historial.
- He repasado cada pieza con explicaciones de la IA para poder defenderla en clase (`ExecutorService`, `AtomicInteger`, `@Version`, ciclo de vida, CVSS, HTTPS en Android).

## Valoración

La IA ha generado la mayor parte del código y de la documentación de mi parte. Mi trabajo ha consistido en dirigirla,
tomar las decisiones, revisar, probar e integrar el resultado con el del equipo. Sin ella no habría llegado al 60 %
en tres días; a cambio, me ha obligado a estudiar a fondo lo generado para poder explicarlo.
