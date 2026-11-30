package tds.gastos.persistencia;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/**
 * Fichero SQLite de la aplicación: da conexiones y crea las tablas si no existen.
 *
 * Cada repositorio JDBC abre una conexión por operación y la cierra al acabar, así no hay
 * conexiones colgadas. Las tablas de gastos, categorías y cuentas las añade el bloque B1.
 */
public class BaseDatos {

    private static final String[] TABLAS = {
        """
        CREATE TABLE IF NOT EXISTS alertas (
            id        INTEGER PRIMARY KEY AUTOINCREMENT,
            limite    TEXT    NOT NULL,
            periodo   TEXT    NOT NULL,
            categoria TEXT
        )""",
        """
        CREATE TABLE IF NOT EXISTS notificaciones (
            id      INTEGER PRIMARY KEY AUTOINCREMENT,
            fecha   TEXT    NOT NULL,
            mensaje TEXT    NOT NULL,
            leida   INTEGER NOT NULL DEFAULT 0
        )"""
    };

    private final String url;

    public BaseDatos(Path fichero) {
        this.url = "jdbc:sqlite:" + Objects.requireNonNull(fichero, "Falta el fichero de la base de datos");
        crearTablas();
    }

    public Connection conectar() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private void crearTablas() {
        try (Connection c = conectar(); Statement st = c.createStatement()) {
            for (String sql : TABLAS) {
                st.executeUpdate(sql);
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("No se pudieron crear las tablas", e);
        }
    }
}
