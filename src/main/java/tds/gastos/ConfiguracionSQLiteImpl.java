package tds.gastos;

import java.nio.file.Path;

import tds.gastos.adapters.repository.impl.AlertaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.BaseDatosSQLite;
import tds.gastos.adapters.repository.impl.CategoriaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.CuentaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.GastoRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.NotificacionRepositorySQLiteImpl;

/**
 * Configuración real de la aplicación: los datos se guardan en SQLite.
 */
public class ConfiguracionSQLiteImpl extends Configuracion {

    /**
     * Un único fichero en la carpeta del usuario, para que la ventana y la línea de comandos usen siempre
     * los mismos datos aunque se lancen desde carpetas distintas, y para que quede fuera del proyecto.
     */
    private static final Path FICHERO_BASE_DATOS =
            Path.of(System.getProperty("user.home"), ".gestion-gastos", "gastos.db");

    public ConfiguracionSQLiteImpl() {
        this(FICHERO_BASE_DATOS);
    }

    /** Con otro fichero, para las pruebas. */
    public ConfiguracionSQLiteImpl(Path fichero) {
        this(new BaseDatosSQLite(fichero));
    }

    private ConfiguracionSQLiteImpl(BaseDatosSQLite baseDatos) {
        super(new GastoRepositorySQLiteImpl(baseDatos), new CategoriaRepositorySQLiteImpl(baseDatos),
                new AlertaRepositorySQLiteImpl(baseDatos), new NotificacionRepositorySQLiteImpl(baseDatos),
                new CuentaRepositorySQLiteImpl(baseDatos), baseDatos);
    }
}
