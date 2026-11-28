# Prueba de usabilidad de reserva de citas

## Objetivo

Comprobar si una persona puede reservar una cita y reconocer su constancia usando el portal del paciente. Duración orientativa de la sesión, entre cinco y diez minutos. Se puede repetir en escritorio y móvil.

## Preparación

Ejecutar `py scripts/Probar-HappyPath.py --mantener`. El comando prepara una aplicación y una base de prueba independientes. La dirección, las cuentas sintéticas y la fecha con disponibilidad quedan en `target/e2e/entorno.json`. Los correos están desactivados en este entorno.

Para observar al participante, usar una ventana privada del navegador y abrir la dirección indicada seguida de `/login/paciente`. Entregar una cuenta de paciente de prueba. Para repetir muchas sesiones, preparar un entorno nuevo o elegir otro horario disponible.

## Tarea que se entrega al participante

«Quieres reservar una consulta de control de Cardiología en la sede San Borja con la Dra. Valeria Medina Prueba. Inicia sesión con los datos entregados, busca disponibilidad para la fecha indicada, elige un horario de la mañana y termina la reserva. Al finalizar, identifica el código que acredita la reserva y comprueba que puedes encontrar la cita en Mis citas».

## Happy path esperado

| Paso | Acción | Resultado esperado |
|---|---|---|
| 1 | Iniciar sesión con DNI y contraseña | Se muestra el inicio del paciente |
| 2 | Abrir Programar cita y Buscar cita | Se muestran los filtros de reserva directa |
| 3 | Elegir sede, Cardiología, médico, motivo y fecha; buscar | Se muestran cupos disponibles de la mañana |
| 4 | Elegir una hora y reservar | Se muestra el resumen con una retención temporal |
| 5 | Revisar el resumen y finalizar | Aparece «Tu cita está reservada» y un código de cita |
| 6 | Abrir Mis citas | Se ve la cita con el mismo médico, fecha y hora |

## Registro del observador

El observador deja que la persona actúe y anota cuándo pide ayuda, se detiene o interpreta un mensaje de forma distinta a la esperada. Detener el cronómetro cuando la persona identifica la constancia. La pregunta final es «Del 1 al 5, ¿qué tan fácil te resultó reservar la cita?».

| Participante | Dispositivo | Completó la tarea | Tiempo | Errores o retrocesos | Ayudas solicitadas | Facilidad 1–5 | Observaciones |
|---|---|---|---|---|---|---|---|
| U01 | | | | | | | |
| U02 | | | | | | | |
| U03 | | | | | | | |

La tabla se completa durante sesiones reales. Las ejecuciones de Selenium se registran como pruebas funcionales automatizadas. Los resultados con participantes sirven para valorar facilidad de uso.

## Evidencias

La prueba automatizada `ReservaHappyPathIT` recorre el login, los filtros, la selección de médico y hora, la reserva y su constancia en escritorio y móvil. Las capturas se generan en `target/e2e/capturas` y los resultados de JUnit en `target/failsafe-reports`. Para la prueba con personas, registrar los resultados de la tabla y una captura final de cada sesión con su código de participante.
