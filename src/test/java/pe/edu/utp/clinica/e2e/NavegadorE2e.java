package pe.edu.utp.clinica.e2e;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import static org.junit.jupiter.api.Assertions.*;

final class NavegadorE2e implements AutoCloseable {
    final EdgeDriver driver;
    final WebDriverWait espera;
    final String base;
    private final String password;

    NavegadorE2e(int ancho) {
        this(ancho, System.getenv("CLINICA_E2E_URL"), System.getenv("CLINICA_E2E_PASSWORD"),
                "true".equals(System.getenv("CLINICA_E2E_VISIBLE")));
    }

    NavegadorE2e(int ancho, DatosReserva datos) {
        this(ancho, datos.url(), datos.password(), datos.visible());
    }

    private NavegadorE2e(int ancho, String url, String password, boolean visible) {
        this.base = DatosReserva.validarUrl(url);
        this.password = password;
        var opciones = new EdgeOptions();
        if (!visible) opciones.addArguments("--headless=new");
        opciones.addArguments("--window-size=1440,1000", "--lang=es-PE", "--disable-notifications");
        driver = new EdgeDriver(opciones);
        espera = new WebDriverWait(driver, Duration.ofSeconds(40));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(45));
        viewport(ancho);
    }

    void viewport(int ancho) {
        driver.executeCdpCommand("Emulation.setDeviceMetricsOverride", Map.of(
                "width", ancho, "height", ancho < 900 ? 844 : 1000,
                "deviceScaleFactor", 1, "mobile", ancho < 900));
    }

    void login(String identificador, boolean personal) {
        driver.get(base + (personal ? "/login/personal" : "/login/paciente"));
        visible(By.id("identificador")).sendKeys(identificador);
        visible(By.id("password")).sendKeys(password);
        click(By.cssSelector("form[action$='/login/" + (personal ? "personal" : "paciente") + "'] button[type='submit']"));
        espera.until(d -> !d.getCurrentUrl().contains("/login"));
        sinErrorServidor();
    }

    WebElement visible(By selector) {
        return espera.until(ExpectedConditions.visibilityOfElementLocated(selector));
    }

    void click(By selector) {
        var elemento = visible(selector);
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", elemento);
        espera.until(ExpectedConditions.elementToBeClickable(elemento)).click();
    }

    void captura(String nombre) throws IOException {
        var carpeta = Path.of("target", "e2e", "capturas");
        Files.createDirectories(carpeta);
        Files.copy(driver.getScreenshotAs(OutputType.FILE).toPath(), carpeta.resolve(nombre + ".png"),
                StandardCopyOption.REPLACE_EXISTING);
    }

    void sinErrorServidor() {
        var texto = driver.findElement(By.tagName("body")).getText();
        assertFalse(texto.contains("ERROR 500"), texto);
        assertFalse(texto.contains("HTTP Status 500"), texto);
        assertFalse(texto.contains("ERROR 404"), texto);
        assertFalse(texto.contains("Exception Report"), texto);
    }

    void sinDesbordamiento() {
        var desbordamiento = (Number) driver.executeScript(
                "return document.documentElement.scrollWidth - window.innerWidth");
        assertTrue(desbordamiento.intValue() <= 1,
                () -> "Desbordamiento horizontal de " + desbordamiento + " px en " + driver.getCurrentUrl());
        var recortados = driver.executeScript("""
                return [...document.querySelectorAll('main h1,main h2,main h3,main input:not([type=hidden]),main select,main .mode-card,main .btn-card-action')]
                    .filter(e => { const r=e.getBoundingClientRect(); return r.width>0 && r.height>0 &&
                        getComputedStyle(e).visibility==='visible' && (r.left < -1 || r.right > innerWidth+1); })
                    .map(e => e.id || e.className || e.tagName);
                """);
        assertEquals(java.util.List.of(), recortados,
                () -> "Controles fuera de pantalla en " + driver.getCurrentUrl());
    }

    @Override public void close() { driver.quit(); }
}
