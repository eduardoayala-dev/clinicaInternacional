# API de gestión de citas

Todos los endpoints responden con JSON: `code`, `message` y `data`. La API de citas requiere iniciar sesión como paciente mediante el portal. En los POST, conserva la cookie de sesión y envía el token vigente en `X-CSRF-Token`. Los parámetros del POST se envían como `application/x-www-form-urlencoded`.

| Método y ruta | Parámetros | Éxito |
| --- | --- | --- |
| GET /api/medicos | idEspecialidad, idSede opcional | 200 y lista de médicos |
| GET /api/horarios | idMedico, fecha opcional | 200 y lista de fechas u horas |
| GET /api/v1/citas | — | 200 y próximas citas del paciente autenticado |
| POST /api/v1/citas/retenciones | idMedico, fecha, hora | 201 y el identificador de retención |
| POST /api/v1/citas | idMedico, idMotivo, fecha, hora, retencion | 201 e idCita |
| POST /api/v1/citas/{id}/reprogramacion | idMedico, idMotivo, fecha, hora | 200 e idCita de la nueva cita |
| POST /api/v1/citas/{id}/cancelacion | motivo | 200 e idCita |

Fechas en formato `YYYY-MM-DD`, horas en `HH:mm` (Lima). La identidad del paciente se obtiene de la sesión. Un error conserva la misma estructura JSON. Los filtros de sesión y CSRF se aplican antes de las operaciones de escritura.

- [Especificación OpenAPI](openapi-citas.json)
- [Contrato de catálogos](contratos-catalogos.md)
- [Inventario de API propias y gestión de horarios](apis-del-sistema.md)
- [Colección Postman de citas](postman/Gestion-Citas-API.postman_collection.json)

## Circuit breaker de reservas

La reserva web y `POST /api/v1/citas` comparten el circuito `reservarCita`. [ReservaCitaServicio.java](../src/main/java/pe/edu/utp/clinica/service/ReservaCitaServicio.java) usa `@CircuitBreaker(name = "reservarCita", fallbackMethod = "reservarCitaFallback")`, ejecutada mediante Spring AOP. [CircuitoReserva.java](../src/main/java/pe/edu/utp/clinica/dao/CircuitoReserva.java) configura el registro y obtiene el servicio a través del proxy de Spring. `AgendaCitaDAO` mantiene la transacción y los contratos existentes. La ventana considera las últimas 10 operaciones, exige al menos 5 y abre al alcanzar 50 % de fallos técnicos o de operaciones que superan 5 segundos. Los errores de negocio con estado inferior a 500 quedan excluidos.

Mientras está abierto, rechaza nuevas reservas con HTTP 503, código `RESERVAS_TEMPORALMENTE_NO_DISPONIBLES` y `data` nulo. Tras 30 segundos, admite 2 operaciones de prueba. Si ambas funcionan, vuelve a cerrado. Si alcanza el umbral de fallo durante la prueba, vuelve a abierto. Las transiciones aparecen en el log del servidor. Cada instancia de la aplicación mantiene su circuito en memoria.

La comprobación automatizada reproduce fallos, rechazo sin ejecutar la operación, recuperación, reapertura y contratos HTTP de la web y la API.

```powershell
mvn '-Dtest=CircuitoReservaTest,ReservarCitaServletTest,ApiCitasServletTest' test
```

En NetBeans se puede abrir el `pom.xml` como proyecto Maven y ejecutar esas clases desde Test Packages. Para la prueba manual normal, iniciar el entorno con `scripts/Iniciar-Local.ps1 -Jwt -Correo -Gemini`, reservar un cupo y comprobarlo en Mis citas. Detener MySQL también afecta a la autenticación y a la retención, que se ejecutan antes de la reserva. La prueba automatizada permite observar el circuito de reserva de forma aislada.

## Comparación de carga

1. Valida el flujo una vez en local con datos sintéticos. Importa la colección, inicia sesión como paciente en Postman y usa el token vigente del formulario autenticado. Completa los IDs y horarios disponibles.
2. Para carga, usa un entorno aislado. Configura el grupo de solo lectura con sesiones de prueba y horarios publicados. Si mides escrituras, asigna un paciente y cupos válidos por usuario virtual y restaura la base entre ejecuciones.
3. Tras integrar la API, etiqueta el commit medido como `antes-carga-api-citas`. Guarda perfil de usuarios, duración, datos, versión, p50/p95/p99, solicitudes por segundo y errores por ruta.
4. Corrige el cuello de botella observado en `perf/mejoras-despues-de-pruebas-de-carga`. Repite el mismo perfil y documenta la comparación antes de etiquetar el resultado. Consulta el [plan de rendimiento](rendimiento/plan.md) para los criterios de aceptación.
