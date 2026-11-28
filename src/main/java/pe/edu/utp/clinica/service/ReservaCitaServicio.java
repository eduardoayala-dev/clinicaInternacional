package pe.edu.utp.clinica.service;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import pe.edu.utp.clinica.dao.AgendaException;
import java.util.function.Supplier;
import java.util.logging.Logger;

public class ReservaCitaServicio {
    private static final Logger LOGGER = Logger.getLogger(ReservaCitaServicio.class.getName());

    @CircuitBreaker(name = "reservarCita", fallbackMethod = "reservarCitaFallback")
    public int reservarCita(Supplier<Integer> reserva) {
        return reserva.get();
    }

    private int reservarCitaFallback(Supplier<Integer> reserva, CallNotPermittedException error) {
        LOGGER.warning("Circuito reservarCita abierto: reserva rechazada temporalmente.");
        throw new AgendaException(503, "RESERVAS_TEMPORALMENTE_NO_DISPONIBLES",
                "El servicio de reservas no está disponible temporalmente. Inténtalo más tarde.");
    }
}
