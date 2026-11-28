package pe.edu.utp.clinica.e2e;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.ui.ExpectedConditions;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="CLINICA_E2E_URL", matches="http://.*")
class PortalPacienteResponsiveIT {
    @Test void permiteNavegarEnMovilTabletaYEscritorioSinDesbordamiento() throws Exception {
        try (var navegador = new NavegadorE2e(1366)) {
            navegador.login("99009903", false);
            for (int ancho : new int[]{360, 390, 768, 1366}) {
                navegador.viewport(ancho);
                for (String pagina : new String[]{"dashboard", "citas", "historial", "lista-espera", "notificaciones", "perfil"}) {
                    try {
                        navegador.driver.get(navegador.base + "/paciente/" + pagina);
                        navegador.espera.until(d -> !d.findElements(By.cssSelector(".nav-menu")).isEmpty());
                        navegador.sinErrorServidor();
                        navegador.sinDesbordamiento();
                        if (ancho < 900) {
                            navegador.click(By.cssSelector(".patient-menu-toggle"));
                            assertEquals("true", navegador.driver.findElement(By.cssSelector(".patient-menu-toggle")).getDomAttribute("aria-expanded"));
                            navegador.visible(By.cssSelector("#patientNavigation a.nav-item"));
                            navegador.driver.findElement(By.tagName("body")).sendKeys(Keys.ESCAPE);
                            assertEquals("false", navegador.driver.findElement(By.cssSelector(".patient-menu-toggle")).getDomAttribute("aria-expanded"));
                            navegador.espera.until(ExpectedConditions.invisibilityOfElementLocated(By.id("patientNavigation")));
                        }
                        if ("perfil".equals(pagina)) {
                            assertEquals("true", navegador.driver.findElement(By.id("nombresInput")).getDomProperty("readOnly"));
                            assertEquals("true", navegador.driver.findElement(By.id("fechaNacimientoInput")).getDomProperty("readOnly"));
                            assertTrue(navegador.driver.findElement(By.id("emailInput")).getText().contains("example.test"));
                        }
                        navegador.captura("responsive-" + ancho + "-" + pagina);
                    } catch (Exception | AssertionError error) {
                        navegador.captura("responsive-" + ancho + "-" + pagina + "-fallo");
                        throw error;
                    }
                }
            }
        }
    }
}
