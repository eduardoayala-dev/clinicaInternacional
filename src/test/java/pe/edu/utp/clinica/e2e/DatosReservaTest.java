package pe.edu.utp.clinica.e2e;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DatosReservaTest {
    @TempDir Path carpeta;

    @Test void cargaCuentaPrivadaSinPublicarlaEnElResultado() throws Exception {
        Files.writeString(carpeta.resolve(".env.auditoria"), "AUDIT_PACIENTE_USUARIO=99000001\nAUDIT_PACIENTE_PASSWORD=Clave#=Prueba!\n");
        var datos = DatosReserva.cargar(carpeta, Map.of());
        assertEquals(DatosReserva.RAILWAY, datos.url());
        assertEquals("99000001", datos.usuario());
        assertEquals("Clave#=Prueba!", datos.password());
        assertTrue(datos.visible());
        assertFalse(datos.local());
        assertFalse(datos.toString().contains(datos.password()));
        assertFalse(datos.toString().contains(datos.usuario()));
    }

    @Test void conservaElEscenarioLocalCuandoLoPreparaElEjecutor() throws Exception {
        var datos = DatosReserva.cargar(carpeta, Map.of("CLINICA_E2E_URL", "http://localhost:8086",
                "CLINICA_E2E_PASSWORD", "ClaveDePrueba", "CLINICA_E2E_FECHA", "2026-12-01", "CLINICA_E2E_VISIBLE", "false"));
        assertTrue(datos.local());
        assertEquals("2026-12-01", datos.fecha());
        assertFalse(datos.visible());
    }

    @Test void noEnviaCredencialesAOtroDominio() {
        for (String url : new String[]{"https://otro.example.test", "http://clinicainternacional-production.up.railway.app",
                DatosReserva.RAILWAY + "/login", DatosReserva.RAILWAY + "?destino=otro", "https://usuario:clave@clinicainternacional-production.up.railway.app"}) {
            assertThrows(IllegalArgumentException.class, () -> DatosReserva.validarUrl(url));
        }
        assertEquals(DatosReserva.RAILWAY, DatosReserva.validarUrl(DatosReserva.RAILWAY + "/"));
    }

    @Test void permiteEjecutarDesdeUnaLaptopSinArchivosPrivados() throws Exception {
        var datos = DatosReserva.cargar(carpeta, Map.of());
        assertEquals("99009981", datos.usuario());
        assertEquals("ReservaDemo2026!", datos.password());
        assertEquals(DatosReserva.RAILWAY, datos.url());
    }
}
