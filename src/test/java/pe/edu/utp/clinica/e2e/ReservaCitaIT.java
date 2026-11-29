package pe.edu.utp.clinica.e2e;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.Select;
import static org.junit.jupiter.api.Assertions.*;

class ReservaCitaIT {
    private record Opcion(String id, String texto) {}
    private record Seleccion(Opcion medico, String fecha, String hora) {}

    @Test void pacienteReservaCitaYConsultaSuConstancia() throws Exception {
        var datos = DatosReserva.cargar();
        if (datos.local()) {
            reservar(datos, 1366, "99009901", "escritorio");
            reservar(datos, 390, "99009902", "movil");
        } else {
            String evidencia = "railway-" + Instant.now().toString().replaceAll("[^0-9]", "");
            reservar(datos, datos.ancho(), datos.usuario(), evidencia);
        }
    }

    private void reservar(DatosReserva datos, int ancho, String usuario, String evidencia) throws Exception {
        try (var navegador = new NavegadorE2e(ancho, datos)) {
            try {
                navegador.driver.get(navegador.base + "/login/paciente");
                navegador.captura(evidencia + "-01-login");
                navegador.login(usuario, false);
                navegador.captura(evidencia + "-02-inicio");
                Set<LocalDate> ocupados = datos.local() ? Set.of() : diasConCita(navegador);
                if (ancho < 900) navegador.click(By.cssSelector(".patient-menu-toggle"));
                navegador.click(By.cssSelector("a.nav-item[href$='/paciente/citas']"));
                navegador.click(By.cssSelector("button[onclick='iniciarModoDirecto()']"));
                elegir(navegador, "selectSede", datos.sede());
                elegir(navegador, "selectEspecialidad", datos.especialidad());
                navegador.espera.until(d -> !opciones(navegador, "selectMedico").isEmpty());
                navegador.espera.until(d -> !opciones(navegador, "selectMotivo").isEmpty());
                var motivo = opciones(navegador, "selectMotivo").get(0);
                new Select(navegador.visible(By.id("selectMotivo"))).selectByValue(motivo.id());
                Seleccion seleccion = datos.local()
                        ? new Seleccion(opciones(navegador, "selectMedico").stream().filter(o -> o.id().equals("9001")).findFirst().orElseThrow(), datos.fecha(), "")
                        : disponible(navegador, datos, ocupados);
                new Select(navegador.visible(By.id("selectMedico"))).selectByValue(seleccion.medico().id());
                navegador.driver.executeScript("arguments[0].value=arguments[1]; arguments[0].dispatchEvent(new Event('change',{bubbles:true}));",
                        navegador.visible(By.id("inputFecha")), seleccion.fecha());
                navegador.click(By.cssSelector(".turno-pill[onclick*=\"'TODOS'\"]"));
                navegador.captura(evidencia + "-03-medico-y-filtros");
                navegador.click(By.cssSelector(".btn-buscar-disponibilidad"));
                String tarjeta = "#docScheduleCard_" + seleccion.medico().id();
                navegador.visible(By.cssSelector(tarjeta));
                navegador.sinDesbordamiento();
                navegador.captura(evidencia + "-04-horarios");
                var horarios = navegador.driver.findElements(By.cssSelector(tarjeta + " .slot-pill-btn:not([disabled])"));
                var horario = horarios.stream().filter(h -> seleccion.hora().isEmpty() || h.getText().strip().equals(seleccion.hora()))
                        .findFirst().orElseThrow(() -> new AssertionError("El horario consultado dejó de estar disponible."));
                String hora = horario.getText().strip();
                navegador.driver.executeScript("arguments[0].scrollIntoView({block:'center'});", horario);
                horario.click();
                navegador.click(By.cssSelector(tarjeta + " .btn-reservar-slot"));
                navegador.visible(By.id("btnConfirmarReserva"));
                assertEquals(seleccion.medico().id(), navegador.driver.findElement(By.id("finalIdMedico")).getDomProperty("value"));
                assertEquals(seleccion.fecha(), navegador.driver.findElement(By.id("finalFecha")).getDomProperty("value"));
                assertEquals(hora, navegador.driver.findElement(By.id("finalHora")).getDomProperty("value"));
                assertFalse(navegador.driver.findElement(By.id("finalRetencion")).getDomProperty("value").isBlank());
                navegador.captura(evidencia + "-05-resumen");
                navegador.click(By.id("btnConfirmarReserva"));
                String codigo = navegador.visible(By.id("successCodigoCita")).getText();
                assertTrue(codigo.matches("CI-\\d{4}-\\d{6,}"), "No se obtuvo un código de reserva válido.");
                var resultado = Map.of("url", datos.url(), "codigo", codigo, "medico", seleccion.medico().id(),
                        "fecha", seleccion.fecha(), "hora", hora, "ejecucion", Instant.now().toString());
                Path salida = Path.of("target/e2e");
                Files.createDirectories(salida);
                new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(salida.resolve(evidencia + "-resultado.json").toFile(), resultado);
                assertTrue(navegador.visible(By.id("stepSuccessContent")).getText().contains("Tu cita está reservada"));
                assertTrue(normalizar(navegador.visible(By.id("successMedicoCMP")).getText()).contains(normalizar(seleccion.medico().texto())));
                assertEquals(normalizar(motivo.texto()), normalizar(navegador.visible(By.id("successMotivo")).getText()));
                navegador.sinDesbordamiento();
                navegador.captura(evidencia + "-06-constancia");
                navegador.click(By.cssSelector("#stepSuccessContent a[href$='/paciente/historial']"));
                navegador.sinErrorServidor();
                long id = Long.parseLong(codigo.substring(codigo.lastIndexOf('-') + 1));
                var detalle = navegador.visible(By.cssSelector("button[data-cita='CIT-" + id + "']"));
                assertTrue(normalizar(detalle.getDomAttribute("data-medico")).contains(normalizar(seleccion.medico().texto())));
                assertTrue(detalle.getDomAttribute("data-fecha").contains(hora));
                navegador.captura(evidencia + "-07-mis-citas");
                System.out.println("Reserva verificada: " + codigo + " en " + datos.url());
            } catch (Exception | AssertionError error) {
                navegador.captura(evidencia + "-fallo");
                throw error;
            }
        }
    }

    private static Opcion elegir(NavegadorE2e navegador, String id, String preferencia) {
        var opcion = opciones(navegador, id).stream().filter(o -> normalizar(o.texto()).contains(normalizar(preferencia)))
                .findFirst().orElseThrow(() -> new AssertionError("No está disponible el filtro " + id + " configurado."));
        new Select(navegador.visible(By.id(id))).selectByValue(opcion.id());
        return opcion;
    }

    private static List<Opcion> opciones(NavegadorE2e navegador, String id) {
        return new Select(navegador.visible(By.id(id))).getOptions().stream()
                .filter(o -> o.isEnabled() && o.getDomProperty("value").matches("[1-9][0-9]*"))
                .map(o -> new Opcion(o.getDomProperty("value"), o.getText().strip())).toList();
    }

    private static Seleccion disponible(NavegadorE2e navegador, DatosReserva datos, Set<LocalDate> ocupados) {
        LocalDate desde = LocalDate.now(ZoneId.of("America/Lima")).plusDays(1);
        for (var medico : opciones(navegador, "selectMedico").stream().limit(6).toList()) {
            var fechas = lista(consultar(navegador, "/api/horarios?idMedico=" + medico.id()), true).stream()
                    .map(Object::toString).map(LocalDate::parse).filter(f -> !f.isBefore(desde) && !ocupados.contains(f))
                    .filter(f -> datos.fecha().isBlank() || f.toString().equals(datos.fecha())).sorted().limit(4).toList();
            for (var fecha : fechas) {
                var horas = lista(consultar(navegador, "/api/horarios?idMedico=" + medico.id() + "&fecha=" + fecha), true);
                if (!horas.isEmpty()) return new Seleccion(medico, fecha.toString(), horas.get(0).toString());
            }
        }
        throw new AssertionError("No hay un cupo libre compatible con la cuenta y los filtros configurados.");
    }

    private static Set<LocalDate> diasConCita(NavegadorE2e navegador) {
        var dias = new HashSet<LocalDate>();
        for (var item : lista(consultar(navegador, "/api/v1/citas"), false)) {
            if (item instanceof Map<?, ?> cita && cita.get("fechaHora") instanceof String fecha) {
                try { dias.add(LocalDateTime.parse(fecha, DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")).toLocalDate()); }
                catch (java.time.DateTimeException ignored) { }
            }
        }
        return dias;
    }

    private static Map<?, ?> consultar(NavegadorE2e navegador, String ruta) {
        return (Map<?, ?>) navegador.driver.executeAsyncScript("""
                const ruta=arguments[0], completar=arguments[arguments.length-1];
                const controlador=new AbortController(), limite=setTimeout(()=>controlador.abort(),15000);
                fetch(ruta,{credentials:'same-origin',headers:{Accept:'application/json'},signal:controlador.signal})
                    .then(async r=>{let cuerpo={};try{cuerpo=await r.json();}catch(e){}
                        completar({estado:r.status,datos:Array.isArray(cuerpo)?cuerpo:cuerpo.data});})
                    .catch(()=>completar({estado:0,datos:[]})).finally(()=>clearTimeout(limite));
                """, ruta);
    }

    private static List<?> lista(Map<?, ?> respuesta, boolean obligatoria) {
        int estado = ((Number) respuesta.get("estado")).intValue();
        if (obligatoria) assertEquals(200, estado, "No se pudo consultar la disponibilidad del sistema.");
        return estado == 200 && respuesta.get("datos") instanceof List<?> datos ? datos : List.of();
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("\\bdr[a]?\\.\\s*", "").strip();
    }
}
