package pe.edu.utp.clinica.e2e;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.openqa.selenium.By;
import org.openqa.selenium.WindowType;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="CLINICA_E2E_URL", matches="http://.*")
class SesionNavegadorIT {
    @Test void cerrarSesionSincronizaLasDosPestanasDelPaciente() throws Exception {
        try (var navegador = new NavegadorE2e(1366)) {
            navegador.login("99009903", false);
            String primera = navegador.driver.getWindowHandle();
            navegador.driver.switchTo().newWindow(WindowType.TAB);
            navegador.driver.get(navegador.base + "/login/personal");
            navegador.espera.until(d -> d.getCurrentUrl().contains("/paciente/"));
            navegador.click(By.cssSelector("form[action$='/logout'] button[type='submit']"));
            navegador.espera.until(d -> d.getCurrentUrl().contains("/login/paciente"));
            navegador.driver.switchTo().window(primera);
            navegador.espera.until(d -> d.getCurrentUrl().contains("/login"));
            assertEquals("numeric", navegador.visible(By.id("identificador")).getDomAttribute("inputmode"));
            assertTrue(navegador.driver.findElement(By.cssSelector("form[data-comprobar-disponibilidad]"))
                    .getDomProperty("action").endsWith("/login/paciente"));
            navegador.sinErrorServidor();
            navegador.captura("sesion-paciente-dos-pestanas");
        }
    }

    @Test void cerrarSesionDelPersonalRegresaAlAccesoInstitucional() throws Exception {
        try (var navegador = new NavegadorE2e(1366)) {
            navegador.login("medico.e2e@example.test", true);
            navegador.click(By.cssSelector("form[action$='/logout'] button[type='submit']"));
            navegador.espera.until(d -> d.getCurrentUrl().contains("/login/personal"));
            navegador.visible(By.id("identificador"));
            navegador.sinErrorServidor();
            navegador.captura("sesion-personal-cerrada");
        }
    }

    @Test void recuperarContrasenaConservaLaUrlYFuncionaEnMovil() throws Exception {
        try (var navegador = new NavegadorE2e(390)) {
            navegador.driver.get(navegador.base + "/login/paciente");
            assertEquals("numeric", navegador.visible(By.id("identificador")).getDomAttribute("inputmode"));
            navegador.click(By.cssSelector("[data-abrir-recuperacion]"));
            var recuperacion = navegador.visible(By.cssSelector("[data-recuperacion-inline] .contenido-seguridad"));
            assertTrue(recuperacion.getText().contains("Recuperar contraseña"));
            assertTrue(recuperacion.getText().contains("La verificación no está disponible temporalmente"));
            assertTrue(navegador.driver.getCurrentUrl().endsWith("/login/paciente"));
            navegador.sinDesbordamiento();
            navegador.captura("responsive-390-recuperacion");
            navegador.click(By.cssSelector("[data-recuperacion-inline] a.volver"));
            navegador.visible(By.id("identificador"));
            navegador.driver.get(navegador.base + "/login/paciente?action=register");
            navegador.visible(By.id("registroPasoTitulo"));
            assertTrue(navegador.driver.findElement(By.id("registroPasoTitulo")).getText().contains("1 de 4"));
            assertEquals("numeric", navegador.driver.findElement(By.id("regDni")).getDomAttribute("inputmode"));
            navegador.sinDesbordamiento();
            navegador.captura("responsive-390-registro-paso1");
        }
    }
}
