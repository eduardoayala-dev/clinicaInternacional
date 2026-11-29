package pe.edu.utp.clinica.servlet;

import jakarta.servlet.annotation.WebServlet;
import pe.edu.utp.clinica.api.endpoints.MedicoHorariosApiServlet;
import pe.edu.utp.clinica.api.endpoints.AdmisionHorariosApiServlet;
import org.junit.jupiter.api.Test;
import pe.edu.utp.clinica.model.Usuario;
import pe.edu.utp.clinica.support.HttpExchange;
import static org.junit.jupiter.api.Assertions.*;

class ApiHorariosGestionTest {
    @Test void rutasDeApiConservanLosControladoresDelFlujoDeHorarios() {
        assertTrue(java.util.List.of(MedicoHorariosApiServlet.class.getAnnotation(WebServlet.class).urlPatterns())
                .contains("/api/v1/medico/horarios"));
        assertTrue(java.util.List.of(AdmisionHorariosApiServlet.class.getAnnotation(WebServlet.class).urlPatterns())
                .contains("/api/v1/admision/horarios"));
    }

    @Test void medicoYAdmisionDenieganPacientesConContratoJsonSinAccept() throws Exception {
        for (boolean admision : new boolean[]{false, true}) {
            for (String metodo : new String[]{"GET", "POST"}) {
                var x = new HttpExchange();
                x.path = admision ? "/api/v1/admision/horarios" : "/api/v1/medico/horarios";
                x.method = metodo;
                x.session.setAttribute("usuarioLogueado", new Usuario(10, "Paciente", "Prueba",
                        "paciente@example.test", "", "PACIENTE", null, true));
                if (admision) {
                    var servlet = new AdmisionHorariosApiServlet();
                    servlet.init();
                    ((jakarta.servlet.Servlet) servlet).service(x.request, x.response);
                } else {
                    var servlet = new MedicoHorariosApiServlet();
                    servlet.init();
                    ((jakarta.servlet.Servlet) servlet).service(x.request, x.response);
                }
                assertEquals(403, x.status);
                assertTrue(x.contentType.startsWith("application/json"));
                assertTrue(x.body.toString().contains("ACCESO_DENEGADO"));
                assertNull(x.redirect);
            }
        }
    }

    @Test void lasVistasHtmlConservanSuNegociacionDeContenido() {
        var x = new HttpExchange();
        x.path = "/medico/horarios";
        assertFalse(MedicoPortalServlet.json(x.request));
        x.headers.put("Accept", "application/json");
        assertTrue(MedicoPortalServlet.json(x.request));
    }
}
