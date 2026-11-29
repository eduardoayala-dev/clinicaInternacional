package pe.edu.utp.clinica.dao;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import pe.edu.utp.clinica.service.ReservaCitaServicio;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** Banco local de prueba del circuito real. Solo existe en test: no registra citas. */
public final class CircuitoReservaPostman implements AutoCloseable {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final AnnotationConfigApplicationContext contexto;
    private final CircuitBreaker circuito;
    private final ReservaCitaServicio servicio;
    private final HttpServer servidor;
    private final AtomicInteger operaciones = new AtomicInteger();
    private boolean disponible = true;

    CircuitoReservaPostman(int puerto, Duration espera) throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", puerto), 0);
        contexto = CircuitoReserva.crearContexto(espera);
        circuito = contexto.getBean(CircuitBreakerRegistry.class).circuitBreaker("reservarCita");
        servicio = contexto.getBean(ReservaCitaServicio.class);
        servidor.createContext("/pruebas/circuito/", this::atender);
        servidor.start();
    }

    int puerto() { return servidor.getAddress().getPort(); }

    private void atender(HttpExchange peticion) throws IOException {
        int estado = 200;
        String codigo;
        try {
            codigo = ejecutar(peticion);
        } catch (AgendaException e) {
            estado = e.status();
            codigo = e.code();
        } catch (IOException | IllegalArgumentException e) {
            estado = 400;
            codigo = "SOLICITUD_INVALIDA";
        }
        byte[] cuerpo = JSON.writeValueAsBytes(Map.of("code", codigo, "pruebaAislada", true,
                "circuito", circuito.getState().name(), "operacionesEjecutadas", operaciones.get(),
                "dependenciaDisponible", disponible));
        peticion.getResponseHeaders().set("Content-Type", "application/json;charset=UTF-8");
        peticion.getResponseHeaders().set("Cache-Control", "no-store");
        peticion.sendResponseHeaders(estado, cuerpo.length);
        try (var salida = peticion.getResponseBody()) { salida.write(cuerpo); }
        finally { peticion.close(); }
    }

    private String ejecutar(HttpExchange peticion) throws IOException {
        String ruta = peticion.getRequestURI().getPath();
        if (ruta.equals("/pruebas/circuito/estado") && peticion.getRequestMethod().equals("GET")) return "ESTADO_OBTENIDO";
        if (!peticion.getRequestMethod().equals("POST")) throw new AgendaException(405, "METODO_NO_PERMITIDO", "Utiliza POST.");
        return switch (ruta) {
            case "/pruebas/circuito/reiniciar" -> {
                circuito.reset(); operaciones.set(0); disponible = true;
                yield "PRUEBA_REINICIADA";
            }
            case "/pruebas/circuito/dependencia" -> {
                byte[] cuerpo = peticion.getRequestBody().readNBytes(257);
                if (cuerpo.length > 256) throw new IllegalArgumentException("Cuerpo excesivo");
                var datos = JSON.readTree(cuerpo);
                if (datos == null || !datos.isObject() || datos.size() != 1 || !datos.path("disponible").isBoolean())
                    throw new IllegalArgumentException("Indica disponible como booleano");
                disponible = datos.path("disponible").booleanValue();
                yield "DEPENDENCIA_CONFIGURADA";
            }
            case "/pruebas/circuito/reserva" -> {
                servicio.reservarCita(() -> {
                    operaciones.incrementAndGet();
                    if (!disponible) throw new AgendaException(503, "AGENDA_NO_DISPONIBLE", "Fallo técnico controlado de prueba.");
                    return 1;
                });
                yield "OPERACION_DE_PRUEBA_EJECUTADA";
            }
            default -> throw new AgendaException(404, "RUTA_NO_ENCONTRADA", "Ruta de prueba desconocida.");
        };
    }

    @Override public void close() { servidor.stop(0); contexto.close(); }

    public static void main(String[] args) throws IOException {
        var prueba = new CircuitoReservaPostman(8087, Duration.ofSeconds(30));
        Runtime.getRuntime().addShutdownHook(new Thread(prueba::close));
        System.out.println("Postman: http://127.0.0.1:8087/pruebas/circuito/estado");
        System.out.println("Prueba aislada con el servicio real y fallos controlados. No crea citas ni usa MySQL.");
    }
}
