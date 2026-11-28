package pe.edu.utp.clinica.e2e;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.Select;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="CLINICA_E2E_URL", matches="http://.*")
class ReservaHappyPathIT {
    @Test void reservaCompletaDesdeLoginHastaConstanciaEnEscritorio() throws Exception {
        reservar(1366, "99009901", "escritorio");
    }

    @Test void reservaCompletaDesdeLoginHastaConstanciaEnMovil() throws Exception {
        reservar(390, "99009902", "movil");
    }

    private void reservar(int ancho, String dni, String evidencia) throws Exception {
        try (var navegador = new NavegadorE2e(ancho)) {
            try {
                navegador.driver.get(navegador.base + "/login/paciente");
                navegador.captura(evidencia + "-01-login");
                navegador.login(dni, false);
                navegador.captura(evidencia + "-02-inicio");
                if (ancho < 900) navegador.click(By.cssSelector(".patient-menu-toggle"));
                navegador.click(By.cssSelector("a.nav-item[href$='/paciente/citas']"));
                navegador.click(By.cssSelector("button[onclick='iniciarModoDirecto()']"));
                new Select(navegador.visible(By.id("selectSede"))).selectByValue("1");
                new Select(navegador.visible(By.id("selectEspecialidad"))).selectByValue("1");
                navegador.espera.until(d -> d.findElements(By.cssSelector("#selectMedico option[value='9001']")).size() == 1);
                new Select(navegador.visible(By.id("selectMedico"))).selectByValue("9001");
                navegador.espera.until(d -> d.findElements(By.cssSelector("#selectMotivo option[value='9001']")).size() == 1);
                new Select(navegador.visible(By.id("selectMotivo"))).selectByValue("9001");
                navegador.driver.executeScript("arguments[0].value=arguments[1]; arguments[0].dispatchEvent(new Event('change',{bubbles:true}));",
                        navegador.visible(By.id("inputFecha")), System.getenv("CLINICA_E2E_FECHA"));
                navegador.captura(evidencia + "-03-medico-y-filtros");
                navegador.click(By.cssSelector(".btn-buscar-disponibilidad"));
                navegador.visible(By.id("docScheduleCard_9001"));
                navegador.sinDesbordamiento();
                navegador.captura(evidencia + "-04-horarios");
                navegador.click(By.cssSelector("#docScheduleCard_9001 .slot-pill-btn:not([disabled])"));
                navegador.click(By.cssSelector("#docScheduleCard_9001 .btn-reservar-slot"));
                navegador.visible(By.id("btnConfirmarReserva"));
                assertEquals("9001", navegador.driver.findElement(By.id("finalIdMedico")).getDomProperty("value"));
                assertFalse(navegador.driver.findElement(By.id("finalRetencion")).getDomProperty("value").isBlank());
                navegador.captura(evidencia + "-05-resumen");
                navegador.click(By.id("btnConfirmarReserva"));
                var codigo = navegador.visible(By.id("successCodigoCita")).getText();
                assertTrue(codigo.matches("CI-\\d{4}-\\d{6,}"), codigo);
                assertTrue(navegador.visible(By.id("stepSuccessContent")).getText().contains("Tu cita está reservada"));
                assertTrue(navegador.visible(By.id("successMedicoCMP")).getText().contains("Medina"));
                assertTrue(navegador.visible(By.id("successMotivo")).getText().contains("Evaluación cardiológica de control"));
                navegador.sinDesbordamiento();
                navegador.captura(evidencia + "-06-constancia");
                navegador.click(By.cssSelector("#stepSuccessContent a[href$='/paciente/historial']"));
                navegador.sinErrorServidor();
                assertTrue(navegador.driver.findElement(By.tagName("body")).getText().contains("Medina"));
                navegador.captura(evidencia + "-07-mis-citas");
            } catch (Exception | AssertionError error) {
                navegador.captura(evidencia + "-fallo");
                throw error;
            }
        }
    }
}
