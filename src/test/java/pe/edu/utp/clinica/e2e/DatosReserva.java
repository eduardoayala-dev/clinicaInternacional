package pe.edu.utp.clinica.e2e;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

record DatosReserva(String url, String usuario, String password, String fecha,
        String sede, String especialidad, int ancho, boolean visible) {
    static final String RAILWAY = "https://clinicainternacional-production.up.railway.app";

    static DatosReserva cargar() throws IOException {
        return cargar(Path.of(""), System.getenv());
    }

    static DatosReserva cargar(Path raiz, Map<String, String> entorno) throws IOException {
        var privado = leer(raiz.resolve(".env.pruebas-web"));
        var auditoria = leer(raiz.resolve(".env.auditoria"));
        var demo = new java.util.Properties();
        try (var recurso = DatosReserva.class.getResourceAsStream("/e2e/cuenta-demostracion.properties")) {
            if (recurso != null) demo.load(recurso);
        }
        String url = validarUrl(entorno.getOrDefault("CLINICA_E2E_URL", privado.getOrDefault("PRUEBA_URL", RAILWAY)));
        boolean local = URI.create(url).getHost().equals("localhost") || URI.create(url).getHost().equals("127.0.0.1");
        String usuario = entorno.getOrDefault("CLINICA_E2E_USUARIO", local ? "99009901"
                : privado.getOrDefault("PRUEBA_PACIENTE_USUARIO", auditoria.getOrDefault("AUDIT_PACIENTE_USUARIO", demo.getProperty("usuario"))));
        String password = entorno.getOrDefault("CLINICA_E2E_PASSWORD", local ? null
                : privado.getOrDefault("PRUEBA_PACIENTE_PASSWORD", auditoria.getOrDefault("AUDIT_PACIENTE_PASSWORD", demo.getProperty("password"))));
        if (usuario == null || usuario.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("Configura la cuenta registrada en .env.auditoria o .env.pruebas-web. No incluyas credenciales en el código.");
        }
        String fecha = entorno.getOrDefault("CLINICA_E2E_FECHA", privado.getOrDefault("PRUEBA_FECHA", ""));
        if (!fecha.isBlank()) LocalDate.parse(fecha);
        if (local && fecha.isBlank()) throw new IllegalStateException("El entorno local necesita CLINICA_E2E_FECHA. Ejecuta Probar-HappyPath.py.");
        int ancho = Integer.parseInt(privado.getOrDefault("PRUEBA_ANCHO", "1366"));
        if (ancho < 360 || ancho > 1920) throw new IllegalArgumentException("PRUEBA_ANCHO debe estar entre 360 y 1920.");
        boolean visible = Boolean.parseBoolean(entorno.getOrDefault("CLINICA_E2E_VISIBLE", privado.getOrDefault("PRUEBA_VISIBLE", "true")));
        return new DatosReserva(url, usuario, password, fecha, privado.getOrDefault("PRUEBA_SEDE", "San Borja"),
                privado.getOrDefault("PRUEBA_ESPECIALIDAD", "Cardiología"), ancho, visible);
    }

    boolean local() {
        return !url.startsWith("https://");
    }

    static String validarUrl(String valor) {
        if (valor == null) throw new IllegalArgumentException("Falta la URL de prueba.");
        URI uri = URI.create(valor);
        boolean raiz = uri.getRawUserInfo() == null && uri.getRawQuery() == null && uri.getRawFragment() == null
                && (uri.getPath() == null || uri.getPath().isEmpty() || uri.getPath().equals("/"));
        boolean local = "http".equals(uri.getScheme()) && ("localhost".equals(uri.getHost()) || "127.0.0.1".equals(uri.getHost()))
                && uri.getPort() > 0;
        boolean railway = "https".equals(uri.getScheme()) && "clinicainternacional-production.up.railway.app".equals(uri.getHost())
                && (uri.getPort() == -1 || uri.getPort() == 443);
        if (!raiz || (!local && !railway)) throw new IllegalArgumentException("La prueba solo admite localhost o el dominio HTTPS del proyecto.");
        return valor.endsWith("/") ? valor.substring(0, valor.length() - 1) : valor;
    }

    private static Map<String, String> leer(Path archivo) throws IOException {
        var valores = new HashMap<String, String>();
        if (!Files.exists(archivo)) return valores;
        for (String linea : Files.readAllLines(archivo)) {
            linea = linea.replace("\uFEFF", "").strip();
            if (linea.startsWith("#") || !linea.contains("=")) continue;
            int separador = linea.indexOf('=');
            String valor = linea.substring(separador + 1).strip();
            if (valor.length() >= 2 && ((valor.startsWith("\"") && valor.endsWith("\""))
                    || (valor.startsWith("'") && valor.endsWith("'")))) valor = valor.substring(1, valor.length() - 1);
            valores.put(linea.substring(0, separador).strip(), valor);
        }
        return valores;
    }

    @Override public String toString() {
        return "DatosReserva[url=" + url + ", credenciales=privadas]";
    }
}
