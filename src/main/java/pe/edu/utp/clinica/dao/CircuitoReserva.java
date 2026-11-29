package pe.edu.utp.clinica.dao;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.spring6.circuitbreaker.configure.CircuitBreakerAspect;
import io.github.resilience4j.spring6.circuitbreaker.configure.CircuitBreakerConfigurationProperties;
import io.github.resilience4j.spring6.fallback.FallbackExecutor;
import io.github.resilience4j.spring6.fallback.configure.FallbackConfiguration;
import io.github.resilience4j.spring6.spelresolver.SpelResolver;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import pe.edu.utp.clinica.service.ReservaCitaServicio;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Logger;

public final class CircuitoReserva {
    private static final Logger LOGGER = Logger.getLogger(CircuitoReserva.class.getName());
    private static AnnotationConfigApplicationContext contexto;

    private CircuitoReserva() {}

    static AnnotationConfigApplicationContext crearContexto(Duration espera) {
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
        var registro = CircuitBreakerRegistry.of(configuracion);
        registro.circuitBreaker("reservarCita").getEventPublisher().onStateTransition(evento ->
                LOGGER.info(() -> "Circuito reservarCita: " + evento.getStateTransition()));
        var nuevo = new AnnotationConfigApplicationContext();
        nuevo.registerBean(CircuitBreakerRegistry.class, () -> registro);
        nuevo.register(Configuracion.class);
        try {
            nuevo.refresh();
            return nuevo;
        } catch (RuntimeException error) {
            nuevo.close();
            throw error;
        }
    }

    private static synchronized ReservaCitaServicio servicio() {
        if (contexto == null) contexto = crearContexto(Duration.ofSeconds(30));
        return contexto.getBean(ReservaCitaServicio.class);
    }

    static int ejecutar(Supplier<Integer> reserva) {
        return servicio().reservarCita(reserva);
    }

    public static synchronized void cerrar() {
        if (contexto != null) {
            contexto.close();
            contexto = null;
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @Import(FallbackConfiguration.class)
    static class Configuracion {
        @Bean ReservaCitaServicio reservaCitaServicio() {
            return new ReservaCitaServicio();
        }

        @Bean CircuitBreakerAspect circuitBreakerAspect(CircuitBreakerRegistry registro,
                FallbackExecutor fallback, SpelResolver expresiones) {
            return new CircuitBreakerAspect(new CircuitBreakerConfigurationProperties(), registro,
                    List.of(), fallback, expresiones);
        }
    }
}
