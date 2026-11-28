package pe.edu.utp.clinica.persistence;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PersistenciaArquitecturaTest {
    @Test void codigoDeProduccionMantieneLasConsultasEnHibernateJpa() throws Exception {
        var sql = Pattern.compile("(?i)\"\\s*(SELECT\\s|INSERT\\s+INTO\\s|UPDATE\\s+\\w+\\s+SET\\s|DELETE\\s+FROM\\s|CREATE\\s+TABLE\\s|ALTER\\s+TABLE\\s|DROP\\s+TABLE\\s)");
        var accesoDirecto = Pattern.compile("\\b(createNativeQuery|prepareStatement|prepareCall|createStatement)\\s*\\(");
        var raiz = Path.of("src/main/java");
        var infracciones = new ArrayList<String>();
        try (var archivos = Files.walk(raiz)) {
            for (Path archivo : archivos.filter(p -> p.toString().endsWith(".java")).toList()) {
                String fuente = Files.readString(archivo);
                if (sql.matcher(fuente).find() || accesoDirecto.matcher(fuente).find()) {
                    infracciones.add(raiz.relativize(archivo).toString());
                }
            }
        }
        assertEquals(java.util.List.of(), infracciones,
                "Se encontraron consultas SQL directas fuera de Hibernate/JPA.");
    }
}
