# API propias del sistema

Las siguientes ocho rutas ofrecen once operaciones de negocio. Los controladores JSON están en `src/main/java/pe/edu/utp/clinica/api/endpoints`; los servicios y DAO reutilizan la misma lógica que los formularios. [OpenAPI](openapi-citas.json) describe sus contratos. Este inventario identifica las interfaces; las nuevas pruebas de interoperabilidad y carga quedan fuera de esta entrega por indicación del responsable del proyecto.

| Método y endpoint | Finalidad y acceso | Entrada | Salida JSON de éxito |
| --- | --- | --- | --- |
| GET `/api/medicos` | Listar médicos disponibles por especialidad | `idEspecialidad`, `idSede` opcional | Lista de médicos en `data` |
| GET `/api/horarios` | Consultar fechas u horas disponibles | `idMedico`, `fecha` opcional; modo semanal: `vista=semana`, `idEspecialidad`, `idSede`, `idMedico`, `desde` | Fechas, horas o resumen semanal en `data` |
| GET `/api/v1/citas` | Consultar las citas del paciente autenticado | Cookie de sesión | Próximas citas |
| POST `/api/v1/citas/retenciones` | Retener un cupo para el paciente | `idMedico`, `fecha`, `hora` | 201 e identificador de retención |
| POST `/api/v1/citas` | Reservar una cita | `idMedico`, `idMotivo`, `fecha`, `hora`, `retencion` | 201 e `idCita` |
| POST `/api/v1/citas/{id}/reprogramacion` | Reprogramar una cita propia | ID en ruta; `idMedico`, `idMotivo`, `fecha`, `hora` | 200 e identificador de la nueva cita |
| POST `/api/v1/citas/{id}/cancelacion` | Cancelar una cita propia | ID en ruta; `motivo` | 200 e `idCita` |
| GET `/api/v1/medico/horarios` | Consultar propuestas del médico autenticado | `pagina` opcional | `PROPUESTAS_OBTENIDAS`, página de propuestas |
| POST `/api/v1/medico/horarios` | Proponer turnos de atención | `dias` repetido (1=lunes…7=domingo), `desde`, `hasta`, `inicio`, `fin`, `minutos` | 201, `PROPUESTA_CREADA`, `{idPropuesta}` |
| GET `/api/v1/admision/horarios` | Consultar propuestas de la sede de admisión | `pagina` opcional | `PROPUESTAS_OBTENIDAS`, página de propuestas |
| POST `/api/v1/admision/horarios` | Aprobar y publicar, o rechazar una propuesta de su sede | `idPropuesta`, `accion=aprobar|rechazar`, `motivo` al rechazar | 200, `PROPUESTA_REVISADA`, `{idPropuesta, turnosPublicados}` |

Todas las respuestas usan `{code, message, data}`. Una página de propuestas contiene `items`, `pagina`, `tamano` y `tieneSiguiente`. Los POST reciben `application/x-www-form-urlencoded`, requieren sesión y token vigente en `X-CSRF-Token`. Fechas ISO `YYYY-MM-DD`, horas `HH:mm`, zona Lima. La identidad y sede se determinan en el servidor; no se aceptan como identidad del actor valores enviados por el cliente.

Los horarios conservan los controles de rol y sede de `MedicoHorariosServlet` y `AdmisionHorariosServlet`. Las rutas web `/medico/horarios` y `/admin/horarios` siguen entregando HTML; las rutas `/api/v1/...` siempre entregan JSON. También se puede solicitar JSON en las rutas web con `Accept: application/json`.

Ejemplo de cuerpo de propuesta, con valores ilustrativos que deben corresponder a fechas futuras:

```text
dias=1&dias=3&desde=2026-12-01&hasta=2026-12-15&inicio=14:00&fin=16:00&minutos=30
```

Ejemplo de respuesta (el ID real lo genera el servidor):

```json
{"code":"PROPUESTA_CREADA","message":"Propuesta enviada a admisión.","data":{"idPropuesta":123}}
```

Otros puntos de integración existentes incluyen `/health/ready` (disponibilidad), `/auth/estado` (estado de sesión), las vistas médicas con negociación JSON y la consulta de documento. Gmail, Gemini y el proveedor de documentos son servicios externos consumidos por la aplicación; no se contabilizan como API propias de gestión de citas.

La validación funcional automatizada crea una propuesta desde el portal médico, la publica desde admisión y comprueba los cupos desde el portal del paciente (`AgendaPublicacionIT`). `ApiHorariosGestionTest` comprueba las rutas, negociación JSON y rechazo de acceso con rol incorrecto. No se presentan estos controles como una ejecución de Postman.

## Ubicación en el código

En NetBeans: Source Packages → `pe.edu.utp.clinica.api.endpoints`.

| Controlador | Rutas |
|---|---|
| `ApiMedicosServlet` | `/api/medicos` |
| `ApiHorariosServlet` | `/api/horarios` |
| `ApiCitasServlet` | `/api/v1/citas` y sus subrutas |
| `ConsultaDniServlet` | POST `/api/v1/documentos/dni/consulta` |
| `MedicoHorariosApiServlet` | `/api/v1/medico/horarios` |
| `AdmisionHorariosApiServlet` | `/api/v1/admision/horarios` |

`api` contiene el contrato y soporte JSON (`ApiResponse`, `ApiJson`, excepciones y parámetros). `api.endpoints` contiene los puntos de entrada HTTP. `servlet` conserva las vistas web. Las entradas API de horarios heredan las operaciones y controles de sus controladores web para compartir las mismas reglas sin duplicarlas. Los servicios y repositorios conservan la lógica y persistencia.

El inventario principal suma once operaciones de gestión de citas y horarios; la consulta de DNI añade una operación propia de integración (doce en total bajo `/api`). Los endpoints técnicos de salud y sesión se describen aparte.
