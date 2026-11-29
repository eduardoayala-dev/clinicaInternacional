# Circuit breaker de reserva de citas

La reserva usa Resilience4j y Spring AOP, manteniendo la aplicación Servlet/JSP en Tomcat y su persistencia JPA. No requiere convertir la aplicación a Spring Boot ni migrar la base de datos.

## Dónde está la anotación

[ReservaCitaServicio.java](../src/main/java/pe/edu/utp/clinica/service/ReservaCitaServicio.java):

```java
@CircuitBreaker(name = "reservarCita", fallbackMethod = "reservarCitaFallback")
public int reservarCita(Supplier<Integer> reserva) {
    return reserva.get();
}
```

La función recibida ejecuta la transacción real de `AgendaCitaDAO` y devuelve el ID generado por la base. Se utiliza el mismo servicio para la reserva web y la API. La llamada pasa por el bean proxy obtenido de Spring; no se instancia el servicio directamente desde el DAO ni se confía en que una anotación sin interceptor funcione.

`CircuitoReserva` crea una sola configuración/registro por aplicación y activa `@EnableAspectJAutoProxy`. El aspecto oficial `CircuitBreakerAspect` interpreta la anotación y resuelve el fallback. El contexto se cierra desde `AppContextListener` al detener Tomcat.

## Fallback y estados

`reservarCitaFallback(Supplier<Integer>, CallNotPermittedException)` maneja el circuito abierto. Devuelve al controlador un error controlado: HTTP 503 y código `RESERVAS_TEMPORALMENTE_NO_DISPONIBLES`. No inventa una constancia ni un ID de cita. Los errores originales de la operación se conservan; el fallback solo coincide con el rechazo del circuito.

| Estado | Comportamiento |
| --- | --- |
| CLOSED | Ejecuta la transacción y registra éxito o fallo técnico |
| OPEN | Invoca el fallback y rechaza nuevas reservas sin ejecutar la transacción |
| HALF_OPEN | Tras 30 segundos permite dos reservas de prueba; si funcionan, cierra, y si alcanza el umbral de fallo, vuelve a abrir |

Ventana de 10 operaciones, mínimo 5, umbral del 50 % de fallos técnicos o llamadas de más de 5 segundos. Errores de negocio inferiores a HTTP 500, como un cupo ocupado, se excluyen. El circuito no reintenta escrituras ni interrumpe una llamada lenta en curso: siguen aplicándose los límites de MySQL. Cada instancia mantiene su propio circuito.

## Cómo comprobarlo y presentarlo

```powershell
mvn "-Dtest=CircuitoReservaTest,ReservarCitaServletTest,ApiCitasServletTest" test
```

En NetBeans: Test Packages → `pe.edu.utp.clinica.dao` → `CircuitoReservaTest` → Test File. En VS Code o Antigravity se puede ejecutar el mismo comando desde la terminal, con JDK 17 y Maven.

Las pruebas usan un contexto Spring real. Comprueban que el servicio es un proxy, que la reserva exitosa se ejecuta una sola vez, que cinco fallos abren el circuito, que la siguiente llamada llega al fallback sin ejecutar la reserva y que la recuperación lo cierra. También comprueban reapertura, exclusión de errores de negocio y los contratos HTTP web/API. En el log aparecen `CLOSED_TO_OPEN`, `OPEN_TO_HALF_OPEN` y `HALF_OPEN_TO_CLOSED`.

Para exponer: mostrar la anotación y el método fallback en el servicio, luego ejecutar las pruebas y explicar los estados. Detener MySQL afecta también al login y a la retención, que ocurren antes de la reserva; no es una demostración aislada del circuito.

Referencia de implementación: [aspecto oficial Resilience4j 2.3.0](https://github.com/resilience4j/resilience4j/blob/v2.3.0/resilience4j-spring6/src/main/java/io/github/resilience4j/spring6/circuitbreaker/configure/CircuitBreakerAspect.java).

## Demostración con Postman

1. Desde la raíz ejecutar `powershell -ExecutionPolicy Bypass -File scripts/Probar-Circuito-Postman.ps1`. Requiere JDK 17 y Maven; mantener la terminal abierta.
2. En Postman, Import → seleccionar `docs/postman/Circuit-Breaker-Reservas.postman_collection.json`.
3. Abrir la colección → Run collection → ejecutar sus quince solicitudes en orden, con una iteración. Dos esperas de 16 segundos respetan el plazo de recuperación de 30 segundos.
4. Mostrar la operación normal (HTTP 200), cinco fallos técnicos (503), el fallback (503 con `RESERVAS_TEMPORALMENTE_NO_DISPONIBLES` y contador detenido en cinco), la recuperación HALF_OPEN y el cierre tras dos operaciones correctas.
5. Guardar capturas del resumen de pruebas, el fallback y los estados de recuperación. Detener la terminal con Ctrl+C.

El banco está en `src/test/java/pe/edu/utp/clinica/dao/CircuitoReservaPostman.java`, escucha únicamente en `127.0.0.1:8087` y no se incluye en el WAR. Utiliza el mismo contexto Spring, servicio anotado, configuración y fallback de producción. La dependencia que ejecuta la operación es controlada, sin acceder a MySQL ni generar citas. Es una prueba aislada de resiliencia por HTTP; la reserva persistida se comprueba por separado mediante Selenium o la colección de la API real. Sus respuestas llevan `pruebaAislada: true`.

Para la diapositiva: «Provocamos cinco fallos técnicos controlados. El circuito abre y rechaza la siguiente solicitud mediante fallback sin ejecutar la operación. Tras 30 segundos admite dos intentos; al resultar correctos, vuelve a cerrado». Mostrar junto a las capturas la anotación de `ReservaCitaServicio` y aclarar el alcance aislado de esta prueba.
