# Clínica Internacional Web 🏥

![Java](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=java&logoColor=white)
![Jakarta EE](https://img.shields.io/badge/Jakarta_EE-10-blue?style=for-the-badge)
![Maven](https://img.shields.io/badge/Apache_Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.0%2B-4479A1?style=for-the-badge&logo=mysql&logoColor=white)

Sistema integral de gestión de citas médicas y reasignación inteligente para la Clínica Internacional, desarrollado bajo el estándar de arquitectura **MVC (Modelo-Vista-Controlador)**.

## Revisión de mejoras de persistencia

La persistencia utiliza JPA con Hibernate y Criteria API para todos los módulos: autenticación, cuentas, catálogos, agenda, citas, atención, lista de espera, correos y reportes. El alcance, los archivos modificados,
las comprobaciones y el acceso a la versión anterior están en
[Persistencia con JPA](docs/persistencia-disponibilidad.md).

## 🔐 Credenciales de Acceso

Para explorar las funcionalidades del sistema, se dispone de las siguientes cuentas de demostración:

| Rol | Usuario / DNI | Contraseña |
|---|---|---|
| **Paciente** | `70976343` | `Lucascool123@` |
| **Médico** | `eduardoayala@yopmail.com` | `Lucascool123@` |
| **Personal Administrativo** | `eduardo@padmin.com` | `Password123!` |
| **Administrador del Sistema (SysAdmin)** | `eduardo@admin.com` | `Password123!` |

> **Nota:** Estas credenciales son exclusivamente para fines académicos y de demostración. No deben utilizarse en un entorno de producción.

## 🚀 Características Principales del Sistema Completo (Aun en fase de desarrollo)

- **Portal del Paciente:** Reserva de citas interactiva mediante un Wizard (Asistente), historial de atenciones y notificaciones.
- **Módulo Administrativo:** Gestión del flujo de trabajo, reasignación inteligente de médicos y panel de estadísticas.
- **Seguridad:** Autenticación y protección de contraseñas mediante el algoritmo de hashing BCrypt.
- **Despliegue Contenerizado:** Entorno configurado para Docker y Docker Compose, facilitando la portabilidad (PaaS).

## 🏗️ Arquitectura y Tecnologías

Este proyecto ha sido estructurado buscando alta cohesión y bajo acoplamiento:

- **Backend:** Java 17, Jakarta EE 10 (Servlets, JSP).
- **Acceso a Datos:** JPA/Hibernate con Criteria API y repositorios para todos los módulos; pool de conexiones con **HikariCP**.
- **Frontend:** HTML5, CSS3 nativo (variables globales), JavaScript (Fetch API/AJAX) y Lucide Icons.
- **Gestión de dependencias:** Apache Maven.
- **Base de Datos:** MySQL 8.0+.
- **Despliegue:** Railway, utilizando Apache Tomcat 10.1 y MySQL.

## 🛠️ Prerrequisitos

- **JDK 17** o superior configurado en las variables de entorno.
- **Apache Maven** instalado.
- **MySQL** (XAMPP/WAMP o servidor local).
- *(Opcional)* Docker Desktop para despliegue por contenedores.

## ⚙️ Instalación y Configuración Local

**1. Clonar el repositorio**

```bash
git clone https://github.com/eduardoayala-dev/clinicaInternacional.git
cd clinicaInternacional
```

**2. Configuración de Base de Datos**

1. Iniciar el servicio de MySQL.
2. Abrir el gestor de base de datos (por ejemplo, phpMyAdmin o Workbench) y crear una base de datos llamada `clinica_db`.
3. Solo en una base vacía de desarrollo, ejecutar `sql/schema.sql` para generar tablas y datos sintéticos.

La aplicación exige `DB_HOST`, `DB_NAME`, `DB_USER` y `DB_PASSWORD`, con una cuenta distinta de `root`. En producción exige TLS con `DB_SSL_MODE=VERIFY_IDENTITY`. MySQL es la única base admitida por la aplicación. Si la conexión falla, se informa el error sin crear una base temporal.

Para una base existente, aplicar `sql/migrations/V001__perfil_paciente.sql` con una cuenta de migración. `sql/schema.sql` recrea tablas y solo debe usarse para una base inicial de desarrollo.

Consultar [conexión, permisos y migración](docs/conexion-segura-bd.md) antes de ejecutar o desplegar. Para Compose, copiar `.env.example` a `.env` y definir las dos contraseñas. Java/Jetty requiere las variables en su proceso; no carga `.env` automáticamente.

**3. Compilación y Ejecución**

El proyecto incluye un servidor embebido Jetty para agilizar el desarrollo.

```bash
mvn clean package
mvn jetty:run
```

La aplicación estará disponible en: `http://localhost:8080/`

## ☁️ Despliegue en Railway

La aplicación se encuentra configurada para su despliegue en Railway mediante dos servicios:

- **Aplicación Java:** Apache Tomcat 10.1 ejecutando el archivo WAR.
- **Base de datos:** MySQL 8.4 alojado en Railway.

La conexión a la base de datos se configura mediante las siguientes variables de entorno:

| Variable | Descripción |
|---|---|
| `DB_HOST` | Dirección del servidor MySQL |
| `DB_PORT` | Puerto de conexión |
| `DB_NAME` | Nombre de la base de datos |
| `DB_USER` | Usuario de MySQL |
| `DB_PASSWORD` | Contraseña de la cuenta limitada |
| `APP_ENV` | `production` en el despliegue |
| `DB_MODE` | `mysql` para datos persistentes |
| `DB_SSL_MODE` | `VERIFY_IDENTITY` obligatorio en producción |
| `DB_TRUSTSTORE_PATH` | Ruta al truststore si la CA no está en Java |
| `DB_TRUSTSTORE_TYPE` | `PKCS12` o `JKS` |
| `DB_TRUSTSTORE_PASSWORD` | Contraseña del truststore, fuera del repositorio |

Estas variables permiten configurar la conexión sin modificar el código. Antes del despliegue, preparar la cuenta limitada, la migración y la CA/hostname del servidor; seguir la [guía de validación MySQL](docs/conexion-segura-bd.md). La configuración del código por sí sola no demuestra que el servicio cloud tenga TLS y permisos correctos.

## Consulta de DNI

La configuración, contrato y pruebas del autocompletado de pacientes están en
[Consulta de DNI](docs/consulta-dni.md). La clave del proveedor se configura únicamente
en el servidor; el registro manual sigue disponible si la consulta falla.

## 🌿 Flujo de Trabajo (GitFlow)

Los contratos y las pruebas de médicos y horarios están en
[Contratos de catálogos médicos](docs/contratos-catalogos.md). La publicación de horarios y la prueba del ciclo de citas están en
[Agendas y reservas locales](docs/agendas-reservas.md).

El equipo de desarrollo sigue una estrategia basada en GitFlow:

- `main`: Rama exclusiva de despliegue en Railway. Recibe versiones validadas mediante un PR desde `develop`.
- `develop`: Rama de integración y pruebas. Es la base y el destino de los PR de funcionalidades y correcciones.
- `feature/*`: Una rama por funcionalidad completa. Por ejemplo, `feature/gestion-citas` puede reunir reserva, reprogramación y cancelación. Los pasos de implementación se registran como commits en la misma rama y se revisan en un único PR.
- `fix/*`: Una rama por fallo concreto de una funcionalidad existente. La corrección y sus pruebas van en el mismo PR hacia `develop`.

Todo commit debe seguir el formato semántico convencional en español. Ej: `feat: implementar módulo de reservas` o `fix: corregir error en conexión a base de datos`.

## API propias

Las API propias están separadas de las vistas JSP para que puedan consumirse desde otro cliente (Postman, una app móvil o un sistema externo). **No están en una carpeta llamada `apis` en la raíz**: en NetBeans se encuentran en **Source Packages → `pe.edu.utp.clinica.api.endpoints`**.

| Recurso | Ubicación exacta | Qué contiene |
| --- | --- | --- |
| Controladores HTTP JSON | [`src/main/java/pe/edu/utp/clinica/api/endpoints`](src/main/java/pe/edu/utp/clinica/api/endpoints) | Servlets anotados con `@WebServlet` que exponen las rutas `/api/...` |
| Contrato de respuestas | [`src/main/java/pe/edu/utp/clinica/api`](src/main/java/pe/edu/utp/clinica/api) | `ApiResponse`, serialización JSON, validación de parámetros y errores HTTP |
| Inventario completo | [`docs/apis-del-sistema.md`](docs/apis-del-sistema.md) | Las 12 operaciones propias, roles, entradas y salidas |
| Especificación interoperable | [`docs/openapi-citas.json`](docs/openapi-citas.json) | Contrato OpenAPI de las operaciones de citas |
| Colección para probar | [`docs/postman/Gestion-Citas-API.postman_collection.json`](docs/postman/Gestion-Citas-API.postman_collection.json) | Solicitudes de Postman para el ciclo de citas |

### Endpoints principales

| Método y endpoint | Finalidad | Implementación |
| --- | --- | --- |
| `GET /api/medicos` | Lista médicos por especialidad y, opcionalmente, sede. | [`ApiMedicosServlet`](src/main/java/pe/edu/utp/clinica/api/endpoints/ApiMedicosServlet.java) |
| `GET /api/horarios` | Consulta fechas, horas o cupos semanales disponibles. | [`ApiHorariosServlet`](src/main/java/pe/edu/utp/clinica/api/endpoints/ApiHorariosServlet.java) |
| `GET /api/v1/citas` | Consulta las citas del paciente autenticado. | [`ApiCitasServlet`](src/main/java/pe/edu/utp/clinica/api/endpoints/ApiCitasServlet.java) |
| `POST /api/v1/citas/retenciones` | Retiene temporalmente un cupo. | [`ApiCitasServlet`](src/main/java/pe/edu/utp/clinica/api/endpoints/ApiCitasServlet.java) |
| `POST /api/v1/citas` | Registra una reserva de cita. | [`ApiCitasServlet`](src/main/java/pe/edu/utp/clinica/api/endpoints/ApiCitasServlet.java) |
| `POST /api/v1/citas/{id}/reprogramacion` | Reprograma una cita propia. | [`ApiCitasServlet`](src/main/java/pe/edu/utp/clinica/api/endpoints/ApiCitasServlet.java) |
| `POST /api/v1/citas/{id}/cancelacion` | Cancela una cita propia. | [`ApiCitasServlet`](src/main/java/pe/edu/utp/clinica/api/endpoints/ApiCitasServlet.java) |
| `GET` / `POST /api/v1/medico/horarios` | Consulta y propone horarios de un médico. | [`MedicoHorariosApiServlet`](src/main/java/pe/edu/utp/clinica/api/endpoints/MedicoHorariosApiServlet.java) |
| `GET` / `POST /api/v1/admision/horarios` | Revisa, aprueba o rechaza horarios de su sede. | [`AdmisionHorariosApiServlet`](src/main/java/pe/edu/utp/clinica/api/endpoints/AdmisionHorariosApiServlet.java) |
| `POST /api/v1/documentos/dni/consulta` | Consulta los datos de un DNI mediante el proveedor configurado. | [`ConsultaDniServlet`](src/main/java/pe/edu/utp/clinica/api/endpoints/ConsultaDniServlet.java) |

Las respuestas siguen el formato `{ "code", "message", "data" }`. Las operaciones protegidas requieren sesión y los `POST` requieren el encabezado `X-CSRF-Token`. Para parámetros, ejemplos de JSON/respuestas y roles, revisar el [inventario de API](docs/apis-del-sistema.md) y el [contrato de gestión de citas](docs/api-citas.md).
