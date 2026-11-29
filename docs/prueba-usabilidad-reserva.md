# Reserva automatizada y prueba de usabilidad

## Ejecución automática desde NetBeans contra Railway

El caso Java está en `src/test/java/pe/edu/utp/clinica/e2e/ReservaCitaIT.java`. Usa JUnit 5 y Selenium WebDriver. Desde NetBeans se ejecuta como un archivo de prueba individual del proyecto Maven.

1. Abrir la carpeta del proyecto con Archivo → Abrir proyecto.
2. Configurar JDK 17 como plataforma Java del proyecto y permitir que Maven resuelva las dependencias del `pom.xml`.
3. Tener Edge instalado y conexión a internet. No se necesita Docker para Railway.
4. Abrir Test Packages → `pe.edu.utp.clinica.e2e` → `ReservaCitaIT.java`.
5. Hacer clic derecho → Test File. No usar Run File: es una prueba JUnit, no una clase con `main`.

El navegador se abre y realiza automáticamente login, selección de sede/especialidad/médico/motivo/fecha, elección de un horario libre, reserva y comprobación de la constancia y de Mis citas. La configuración se lee dentro de Java; no hace falta configurar variables manualmente en el IDE ni ejecutar Python antes.

Ya está registrada en Railway una cuenta pública exclusiva de paciente para esta demostración. Sus datos sintéticos están en `src/test/resources/e2e/cuenta-demostracion.properties`: DNI `99009981` y contraseña `ReservaDemo2026!`. Basta descargar esta rama y ejecutar Test File; no se necesita copiar ningún `.env`. Esta cuenta no tiene acceso médico ni administrativo. Al ser compartida, sus reservas son visibles para quienes utilicen la prueba; úsala solo con datos ficticios.

Opcionalmente, una cuenta privada registrada se configura en `.env.pruebas-web` mediante `PRUEBA_PACIENTE_USUARIO` y `PRUEBA_PACIENTE_PASSWORD`, o en `.env.auditoria` mediante `AUDIT_PACIENTE_USUARIO` y `AUDIT_PACIENTE_PASSWORD`. Estos archivos permanecen excluidos de Git y tienen prioridad sobre la cuenta pública. La prueba solo admite localhost o el dominio HTTPS del proyecto.

Cada ejecución en línea crea una cita confirmada en esa cuenta y puede generar su aviso de correo según la configuración del servidor. Se conservan la cita y la constancia; no se cancelan automáticamente. El catálogo se consulta durante la prueba, sin utilizar los IDs ficticios de la base local. Se evitan las fechas con citas propias cuando la API desplegada permite consultarlas.

Para ejecutar el mismo caso con Maven:

```powershell
mvn "-Dtest=ReservaCitaIT" test
```

## Evidencias de Selenium

- Resultado de JUnit: `target/surefire-reports/TEST-pe.edu.utp.clinica.e2e.ReservaCitaIT.xml`.
- Capturas: `target/e2e/capturas/railway-...`, numeradas desde login hasta Mis citas.
- Constancia de la ejecución: `target/e2e/railway-...-resultado.json`, con dominio, código de reserva, médico, fecha y hora; sin contraseña ni DNI.
- En NetBeans, conservar también una captura de la ventana Test Results y del archivo de prueba abierto para acreditar el IDE utilizado.

La ejecución del 28 de noviembre a las 18:23 (Lima), lanzada mediante Maven, completó un caso sin fallos, errores ni omisiones contra Railway y obtuvo la constancia `CI-2026-002007`. Este resultado acredita la automatización en línea. No se presenta como una ejecución observada desde la interfaz de NetBeans; esa captura debe obtenerse al ejecutar Test File en el IDE.

## Alternativa con entorno local aislado

```powershell
py scripts/Probar-HappyPath.py --clase ReservaCitaIT --visible --mantener
```

Este ejecutor prepara aplicación y base independientes, suministra las variables de entorno y realiza el recorrido en escritorio y móvil con dos pacientes sintéticos. Los accesos y la fecha quedan en `target/e2e/entorno.json`. No utiliza la base ni las credenciales de Railway y no envía correos. Los resultados de integración quedan en `target/failsafe-reports`.

## Usabilidad con participantes

Objetivo: comprobar si una persona puede reservar una cita y reconocer su constancia. Duración orientativa de la sesión, entre cinco y diez minutos. Se puede repetir en escritorio y móvil. Selenium acredita funcionamiento automatizado; las valoraciones de facilidad de uso se recogen con personas reales.

Preparar una cuenta registrada y una fecha con disponibilidad. Entregar la tarea sin señalar dónde hacer clic:

«Quieres reservar una consulta de Cardiología en la sede San Borja. Inicia sesión con los datos entregados, elige un médico y un horario disponible y termina la reserva. Al finalizar, identifica el código de la constancia y encuentra la cita en Mis citas».

| Paso | Acción | Resultado esperado |
|---|---|---|
| 1 | Iniciar sesión | Se muestra el inicio del paciente |
| 2 | Abrir Programar cita y Buscar cita | Se muestran los filtros |
| 3 | Elegir sede, especialidad, médico, motivo y fecha | Se muestran horarios disponibles |
| 4 | Seleccionar hora y revisar el resumen | Se muestra la retención temporal |
| 5 | Confirmar | Aparecen la constancia y el código |
| 6 | Abrir Mis citas | Se encuentra la reserva realizada |

El observador registra tiempo, errores, retrocesos y ayudas. Detiene el cronómetro cuando el participante reconoce la constancia. Al finalizar pregunta: «Del 1 al 5, ¿qué tan fácil te resultó reservar? ¿Qué parte te confundió?».

| Participante | Dispositivo | Completó | Tiempo | Errores o retrocesos | Ayudas | Facilidad 1–5 | Observaciones |
|---|---|---|---|---|---|---|---|
| U01 | | | | | | | |
| U02 | | | | | | | |
| U03 | | | | | | | |

La tabla se completa durante sesiones reales. No se atribuyen a participantes los tiempos ni las valoraciones de Selenium.
