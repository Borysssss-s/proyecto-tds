package tds.gastos;

import java.nio.file.Path;

import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.persistencia.BaseDatos;
import tds.gastos.persistencia.RepositorioAlertasJDBC;
import tds.gastos.persistencia.RepositorioGastosMemoria;
import tds.gastos.persistencia.RepositorioNotificacionesJDBC;

/**
 * Configuración real de la aplicación: aquí se decide qué implementación de cada
 * repositorio usa el controlador (inyección por constructor).
 */
public class ConfiguracionImpl extends Configuracion {

    /** Fichero SQLite en la carpeta desde la que se lanza la aplicación (ignorado en git). */
    private static final Path FICHERO_BD = Path.of("gastos.db");

    private final ControladorGastos controlador;

    public ConfiguracionImpl() {
        BaseDatos bd = new BaseDatos(FICHERO_BD);
        // TODO B1: cambiar RepositorioGastosMemoria por el repositorio JDBC de gastos
        this.controlador = new ControladorGastos(new RepositorioGastosMemoria(),
                new RepositorioAlertasJDBC(bd), new RepositorioNotificacionesJDBC(bd));
    }

    @Override
    public ControladorGastos getControladorGastos() {
        return controlador;
    }

}
