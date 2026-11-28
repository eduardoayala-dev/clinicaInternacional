package pe.edu.utp.clinica.e2e;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.openqa.selenium.By;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="CLINICA_E2E_URL", matches="http://.*")
class PortalesRolesIT {
    @Test void medicoPuedeAbrirTodasLasSeccionesDeSuPortal() throws Exception {
        revisar("medico", "medico.e2e@example.test", ".med-sidebar");
    }

    @Test void admisionPuedeAbrirTodasLasSeccionesDeSuPortal() throws Exception {
        revisar("admision", "admision.e2e@example.test", ".adm-sidebar");
    }

    @Test void administradorPuedeAbrirTodasLasSeccionesDeSuPortal() throws Exception {
        revisar("administrador", "admin.e2e@example.test", ".adm-sidebar");
    }

    private void revisar(String rol, String correo, String menu) throws Exception {
        try (var navegador = new NavegadorE2e(1440)) {
            try {
                navegador.login(correo, true);
                var enlaces = navegador.driver.findElements(By.cssSelector(menu + " a[href]"))
                        .stream().map(e -> e.getDomProperty("href")).filter(href -> href.startsWith(navegador.base))
                        .distinct().toList();
                assertTrue(enlaces.size() >= 5, () -> "Menú incompleto para " + rol + ": " + enlaces);
                int numero = 0;
                for (String enlace : enlaces) {
                    navegador.driver.get(enlace);
                    navegador.sinErrorServidor();
                    assertFalse(navegador.driver.getCurrentUrl().contains("/login"), enlace);
                    assertFalse(navegador.driver.findElement(By.tagName("body")).getText().contains("ERROR 403"), enlace);
                    navegador.captura(rol + "-" + (++numero));
                }
            } catch (Exception | AssertionError error) {
                navegador.captura(rol + "-fallo");
                throw error;
            }
        }
    }
}
