package pe.edu.utp.clinica.e2e;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="CLINICA_E2E_URL", matches="http://.*")
class AgendaPublicacionIT {
    @Test void propuestaMedicaPublicadaPorAdmisionSeOfreceAlPaciente() throws Exception {
        LocalDate fecha = LocalDate.parse(System.getenv("CLINICA_E2E_FECHA")).plusDays(2);
        try (var medico = new NavegadorE2e(1366)) {
            medico.login("medico.e2e@example.test", true);
            medico.click(By.cssSelector("a[href$='/medico/horarios']"));
            medico.click(By.cssSelector("input[name='dias'][value='" + fecha.getDayOfWeek().getValue() + "']"));
            completar(medico, "desde", fecha.toString());
            completar(medico, "hasta", fecha.toString());
            completar(medico, "inicio", "14:00");
            completar(medico, "fin", "15:00");
            medico.captura("agenda-01-propuesta-medico");
            medico.click(By.cssSelector("form[action$='/medico/horarios'] button[type='submit']"));
            assertTrue(medico.visible(By.cssSelector(".hor-mensaje")).getText().contains("Propuesta enviada"));
            medico.captura("agenda-02-propuesta-pendiente");
        }
        try (var admision = new NavegadorE2e(1440)) {
            admision.login("admision.e2e@example.test", true);
            admision.driver.get(admision.base + "/admin/horarios");
            admision.captura("agenda-03-revision-admision");
            admision.click(By.cssSelector(".hor-revision button[value='aprobar']"));
            admision.espera.until(ExpectedConditions.alertIsPresent()).accept();
            assertTrue(admision.visible(By.cssSelector(".hor-mensaje")).getText().contains("Propuesta aprobada"));
            admision.captura("agenda-04-publicada");
        }
        try (var paciente = new NavegadorE2e(1366)) {
            paciente.login("99009903", false);
            paciente.click(By.cssSelector("a.nav-item[href$='/paciente/citas']"));
            paciente.click(By.cssSelector("button[onclick='iniciarModoDirecto()']"));
            new Select(paciente.visible(By.id("selectSede"))).selectByValue("1");
            new Select(paciente.visible(By.id("selectEspecialidad"))).selectByValue("1");
            paciente.espera.until(d -> !d.findElements(By.cssSelector("#selectMedico option[value='9001']")).isEmpty());
            new Select(paciente.visible(By.id("selectMedico"))).selectByValue("9001");
            paciente.espera.until(d -> !d.findElements(By.cssSelector("#selectMotivo option[value='9001']")).isEmpty());
            new Select(paciente.visible(By.id("selectMotivo"))).selectByValue("9001");
            completar(paciente, "inputFecha", fecha.toString());
            paciente.click(By.cssSelector(".turno-pill[onclick*=TARDE]"));
            paciente.click(By.cssSelector(".btn-buscar-disponibilidad"));
            paciente.visible(By.id("docScheduleCard_9001"));
            var horas = paciente.driver.findElements(By.cssSelector("#docScheduleCard_9001 .slot-pill-btn"))
                    .stream().map(e -> e.getText()).toList();
            assertEquals(java.util.List.of("14:00", "14:30"), horas);
            paciente.captura("agenda-05-cupos-disponibles-paciente");
        }
    }

    private void completar(NavegadorE2e navegador, String id, String valor) {
        navegador.driver.executeScript("arguments[0].value=arguments[1]; arguments[0].dispatchEvent(new Event('change',{bubbles:true}));",
                navegador.visible(By.id(id)), valor);
    }
}
