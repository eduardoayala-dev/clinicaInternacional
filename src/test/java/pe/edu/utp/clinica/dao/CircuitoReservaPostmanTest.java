package pe.edu.utp.clinica.dao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CircuitoReservaPostmanTest {
    private final HttpClient cliente = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    private HttpResponse<String> enviar(CircuitoReservaPostman banco, String metodo, String ruta, String cuerpo) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + banco.puerto() + "/pruebas/circuito/" + ruta))
                .timeout(Duration.ofSeconds(5));
        builder.method(metodo, HttpRequest.BodyPublishers.ofString(cuerpo));
        return cliente.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode cuerpo(HttpResponse<String> respuesta, int esperado) throws Exception {
        assertEquals(esperado, respuesta.statusCode());
        var datos = json.readTree(respuesta.body());
        assertTrue(datos.path("pruebaAislada").asBoolean());
        return datos;
    }

    @Test void demuestraFallosFallbackYRecuperacionPorHttpSinRegistrarCitas() throws Exception {
        try (var banco = new CircuitoReservaPostman(0, Duration.ofSeconds(1))) {
            cuerpo(enviar(banco,"POST","dependencia","{\"disponible\":false}"),200);
            for (int i=0; i<5; i++) {
                assertEquals("AGENDA_NO_DISPONIBLE", cuerpo(enviar(banco,"POST","reserva",""),503).path("code").asText());
            }
            var rechazo = cuerpo(enviar(banco,"POST","reserva",""),503);
            assertEquals("RESERVAS_TEMPORALMENTE_NO_DISPONIBLES",rechazo.path("code").asText());
            assertEquals(5,rechazo.path("operacionesEjecutadas").asInt());
            cuerpo(enviar(banco,"POST","dependencia","{\"disponible\":true}"),200);
            Thread.sleep(1100);
            assertEquals("HALF_OPEN", cuerpo(enviar(banco,"POST","reserva",""),200).path("circuito").asText());
            assertEquals("CLOSED", cuerpo(enviar(banco,"POST","reserva",""),200).path("circuito").asText());
        }
    }

    @Test void rechazaMetodosYCuerposInvalidos() throws Exception {
        try (var banco = new CircuitoReservaPostman(0, Duration.ofSeconds(30))) {
            cuerpo(enviar(banco,"GET","reserva",""),405);
            cuerpo(enviar(banco,"POST","dependencia","{\"disponible\":\"no\"}"),400);
            cuerpo(enviar(banco,"POST","otra",""),404);
            assertEquals(0,cuerpo(enviar(banco,"GET","estado",""),200).path("operacionesEjecutadas").asInt());
        }
    }
}
