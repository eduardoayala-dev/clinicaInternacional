package pe.edu.utp.clinica.dao;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import pe.edu.utp.clinica.service.ReservaCitaServicio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CircuitoReservaTest {
    private AnnotationConfigApplicationContext contexto;
    private CircuitBreaker circuito;
    private ReservaCitaServicio servicio;

    @BeforeEach void iniciar() {
        iniciar(Duration.ofSeconds(30));
    }

    private void iniciar(Duration espera) {
        if (contexto != null) contexto.close();
        contexto = CircuitoReserva.crearContexto(espera);
        circuito = contexto.getBean(CircuitBreakerRegistry.class).circuitBreaker("reservarCita");
        servicio = contexto.getBean(ReservaCitaServicio.class);
    }

    @AfterEach void cerrar() {
        contexto.close();
    }

    @Test void anotacionRealInterceptaLaReservaExitosaUnaSolaVez() {
        assertTrue(AopUtils.isAopProxy(servicio));
        var llamadas = new AtomicInteger();
        assertEquals(123, servicio.reservarCita(() -> {
            llamadas.incrementAndGet();
            return 123;
        }));
        assertEquals(1, llamadas.get());
        assertEquals(1, circuito.getMetrics().getNumberOfSuccessfulCalls());
    }

    @Test void falloTecnicoOriginalSePropagaSinConfirmarUnaCita() {
        var original = new AgendaException(503, "AGENDA_NO_DISPONIBLE", "Fallo de conexión");
        assertSame(original, assertThrows(AgendaException.class, () -> servicio.reservarCita(() -> { throw original; })));
        assertEquals(1, circuito.getMetrics().getNumberOfFailedCalls());
    }

    @Test void abreTrasFallosYRechazaSinEjecutarLaReserva() {
        var llamadas = new AtomicInteger();
        for (int i = 0; i < 5; i++) {
            assertThrows(AgendaException.class, () -> servicio.reservarCita(() -> {
                llamadas.incrementAndGet();
                throw new AgendaException(503, "AGENDA_NO_DISPONIBLE", "Fallo de conexión");
            }));
        }
        assertEquals(CircuitBreaker.State.OPEN, circuito.getState());
        var error = assertThrows(AgendaException.class, () -> servicio.reservarCita(() -> {
            llamadas.incrementAndGet();
            return 123;
        }));
        assertEquals(503, error.status());
        assertEquals("RESERVAS_TEMPORALMENTE_NO_DISPONIBLES", error.code());
        assertEquals(5, llamadas.get());
    }

    @Test void erroresDeNegocioNoAbrenElCircuito() {
        for (int i = 0; i < 12; i++) {
            assertThrows(AgendaException.class, () -> servicio.reservarCita(() -> {
                throw new AgendaException(409, "HORARIO_NO_DISPONIBLE", "Cupo ocupado");
            }));
        }
        assertEquals(CircuitBreaker.State.CLOSED, circuito.getState());
        assertEquals(0, circuito.getMetrics().getNumberOfFailedCalls());
        assertEquals(123, servicio.reservarCita(() -> 123));
    }

    @Test void permitePruebasTrasLaEsperaYCierraAlRecuperarse() throws InterruptedException {
        iniciar(Duration.ofMillis(20));
        circuito.transitionToOpenState();
        Thread.sleep(50);
        assertEquals(123, servicio.reservarCita(() -> 123));
        assertEquals(CircuitBreaker.State.HALF_OPEN, circuito.getState());
        assertEquals(124, servicio.reservarCita(() -> 124));
        assertEquals(CircuitBreaker.State.CLOSED, circuito.getState());
    }

    @Test void reabreSiLaRecuperacionFalla() {
        circuito.transitionToOpenState();
        circuito.transitionToHalfOpenState();
        for (int i = 0; i < 2; i++) {
            assertThrows(AgendaException.class, () -> servicio.reservarCita(() -> {
                throw new AgendaException(503, "AGENDA_NO_DISPONIBLE", "Fallo de conexión");
            }));
        }
        assertEquals(CircuitBreaker.State.OPEN, circuito.getState());
    }
}
