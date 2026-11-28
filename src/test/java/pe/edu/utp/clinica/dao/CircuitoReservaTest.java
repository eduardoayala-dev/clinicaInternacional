package pe.edu.utp.clinica.dao;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CircuitoReservaTest {
    @Test void abreTrasFallosYRechazaSinEjecutarLaReserva() {
        var circuito = CircuitoReserva.crear(Duration.ofSeconds(30));
        var llamadas = new AtomicInteger();
        for (int i = 0; i < 5; i++) {
            assertThrows(AgendaException.class, () -> CircuitoReserva.ejecutar(circuito, () -> {
                llamadas.incrementAndGet();
                throw new AgendaException(503, "AGENDA_NO_DISPONIBLE", "Fallo de conexión");
            }));
        }
        assertEquals(CircuitBreaker.State.OPEN, circuito.getState());
        var error = assertThrows(AgendaException.class, () -> CircuitoReserva.ejecutar(circuito, () -> {
            llamadas.incrementAndGet();
            return 123;
        }));
        assertEquals(503, error.status());
        assertEquals("RESERVAS_TEMPORALMENTE_NO_DISPONIBLES", error.code());
        assertEquals(5, llamadas.get());
    }

    @Test void erroresDeNegocioNoAbrenElCircuito() {
        var circuito = CircuitoReserva.crear(Duration.ofSeconds(30));
        for (int i = 0; i < 12; i++) {
            assertThrows(AgendaException.class, () -> CircuitoReserva.ejecutar(circuito, () -> {
                throw new AgendaException(409, "HORARIO_NO_DISPONIBLE", "Cupo ocupado");
            }));
        }
        assertEquals(CircuitBreaker.State.CLOSED, circuito.getState());
        assertEquals(0, circuito.getMetrics().getNumberOfFailedCalls());
        assertEquals(123, CircuitoReserva.ejecutar(circuito, () -> 123));
    }

    @Test void permitePruebasTrasLaEsperaYCierraAlRecuperarse() throws InterruptedException {
        var circuito = CircuitoReserva.crear(Duration.ofMillis(20));
        circuito.transitionToOpenState();
        Thread.sleep(50);
        assertEquals(123, CircuitoReserva.ejecutar(circuito, () -> 123));
        assertEquals(CircuitBreaker.State.HALF_OPEN, circuito.getState());
        assertEquals(124, CircuitoReserva.ejecutar(circuito, () -> 124));
        assertEquals(CircuitBreaker.State.CLOSED, circuito.getState());
    }

    @Test void reabreSiLaRecuperacionFalla() {
        var circuito = CircuitoReserva.crear(Duration.ofSeconds(30));
        circuito.transitionToOpenState();
        circuito.transitionToHalfOpenState();
        for (int i = 0; i < 2; i++) {
            assertThrows(AgendaException.class, () -> CircuitoReserva.ejecutar(circuito, () -> {
                throw new AgendaException(503, "AGENDA_NO_DISPONIBLE", "Fallo de conexión");
            }));
        }
        assertEquals(CircuitBreaker.State.OPEN, circuito.getState());
    }
}
