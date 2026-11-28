package pe.edu.utp.clinica.dao;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.time.Duration;
import java.util.function.Supplier;
import java.util.logging.Logger;

final class CircuitoReserva {
    private static final Logger LOGGER = Logger.getLogger(CircuitoReserva.class.getName());
    private static final CircuitBreaker CIRCUITO = crear(Duration.ofSeconds(30));

    private CircuitoReserva() {}

    static CircuitBreaker crear(Duration espera) {
        var configuracion = CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50)
                .slowCallDurationThreshold(Duration.ofSeconds(5))
                .slowCallRateThreshold(50)
                .waitDurationInOpenState(espera)
                .permittedNumberOfCallsInHalfOpenState(2)
                .ignoreException(error -> error instanceof AgendaException agenda && agenda.status() < 500)
                .build();
        var circuito = CircuitBreaker.of("reservarCita", configuracion);
        circuito.getEventPublisher().onStateTransition(evento ->
                LOGGER.info(() -> "Circuito reservarCita: " + evento.getStateTransition()));
        return circuito;
    }

    static <T> T ejecutar(Supplier<T> reserva) {
        return ejecutar(CIRCUITO, reserva);
    }

    static <T> T ejecutar(CircuitBreaker circuito, Supplier<T> reserva) {
        try {
            return circuito.executeSupplier(reserva);
        } catch (CallNotPermittedException error) {
            throw new AgendaException(503, "RESERVAS_TEMPORALMENTE_NO_DISPONIBLES",
                    "El servicio de reservas no está disponible temporalmente. Inténtalo más tarde.");
        }
    }
}
