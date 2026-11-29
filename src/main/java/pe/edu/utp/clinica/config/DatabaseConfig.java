package pe.edu.utp.clinica.config;

import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Logger;

public class DatabaseConfig {

    private static final Logger LOGGER = Logger.getLogger(DatabaseConfig.class.getName());
    private static volatile HikariDataSource dataSource;
    private static final Object POOL_LOCK = new Object();

    private static void inicializarBaseDatos() throws SQLException {
        synchronized (POOL_LOCK) {
            inicializarBajoBloqueo();
        }
    }

    private static void inicializarBajoBloqueo() throws SQLException {
        if (dataSource != null && !dataSource.isClosed()) return;
        DatabaseSettings settings = configuracion();
        SQLException ultimoError = null;
        int intentos = settings.isProduction() ? 5 : 1;
        for (int intento = 1; intento <= intentos; intento++) {
            if (dataSource != null && !dataSource.isClosed()) return;
            try {
                publicarPool(abrirPool(settings));
                LOGGER.info("Conexión MySQL establecida con la política TLS configurada.");
                return;
            } catch (SQLException e) {
                ultimoError = new SQLException("No se pudo conectar con MySQL (intento "
                        + intento + "/" + intentos + ")", "08001", e);
                LOGGER.warning(ultimoError.getMessage() + ": " + diagnosticoSeguro(e));
                if (intento < intentos) esperarReintento();
            }
        }
        throw ultimoError;
    }

    private static DatabaseSettings configuracion() throws SQLException {
        try {
            return new DatabaseSettings(System.getenv());
        } catch (IllegalArgumentException e) {
            throw new SQLException("Configuración de base de datos inválida: " + e.getMessage());
        }
    }

    private static HikariDataSource abrirPool(DatabaseSettings settings) throws SQLException {
        HikariDataSource candidato = null;
        try {
            candidato = new HikariDataSource(settings.mysqlConfig());
            try (Connection conexion = candidato.getConnection()) {
                if (!conexion.isValid(5)) throw new SQLException("Conexión MySQL no válida");
            }
            return candidato;
        } catch (SQLException | RuntimeException e) {
            if (candidato != null) candidato.close();
            throw new SQLException("No se pudo abrir el pool MySQL", "08001", e);
        }
    }

    private static void publicarPool(HikariDataSource candidato) {
        synchronized (POOL_LOCK) {
            dataSource = candidato;
            POOL_LOCK.notifyAll();
        }
    }

    private static void esperarReintento() throws SQLException {
        synchronized (POOL_LOCK) {
            long fin = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(3);
            try {
                while (dataSource == null || dataSource.isClosed()) {
                    long restantes = fin - System.nanoTime();
                    if (restantes <= 0) return;
                    java.util.concurrent.TimeUnit.NANOSECONDS.timedWait(POOL_LOCK, restantes);
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new SQLException("Interrumpido mientras se esperaba a MySQL", ex);
            }
        }
    }

    private DatabaseConfig() {
    }

    public static String diagnosticoSeguro(Throwable error) {
        StringBuilder resultado = new StringBuilder();
        var visitados = java.util.Collections.newSetFromMap(
                new java.util.IdentityHashMap<Throwable, Boolean>());
        for (Throwable causa = error; causa != null && visitados.add(causa)
                && visitados.size() <= 12; causa = causa.getCause()) {
            if (!resultado.isEmpty()) resultado.append(" -> ");
            resultado.append(causa.getClass().getSimpleName());
            if (causa instanceof SQLException sql) {
                String estado = sql.getSQLState();
                if (estado != null && estado.matches("[A-Za-z0-9]{5}")) {
                    resultado.append(" SQLState=").append(estado);
                }
                resultado.append(" codigo=").append(sql.getErrorCode());
            }
        }
        return resultado.toString();
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource == null || dataSource.isClosed()) {
            inicializarBaseDatos();
        }
        return dataSource.getConnection();
    }

    public static void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            LOGGER.info("Pool de conexiones cerrado limpiamente.");
        }
    }
}
