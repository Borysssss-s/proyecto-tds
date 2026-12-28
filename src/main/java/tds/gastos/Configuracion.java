package tds.gastos;

import tds.gastos.adapters.repository.AlertaRepository;
import tds.gastos.adapters.repository.CategoriaRepository;
import tds.gastos.adapters.repository.CuentaRepository;
import tds.gastos.adapters.repository.GastoRepository;
import tds.gastos.adapters.repository.NotificacionRepository;
import tds.gastos.adapters.repository.Transaccion;
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.controladores.ControladorImportacion;
import tds.gastos.vista.SceneManager;

/**
 * Almacena los controladores y servicios de la aplicación (Singleton).
 *
 * Aquí se crean los controladores y se conectan entre sí. Cada subclase solo decide qué
 * implementación de los repositorios se usa. El programa principal elige una:
 *
 * <pre>
 *      Configuracion.setInstancia(configuracionConcreta)
 * </pre>
 *
 * El resto de clases acceden a esta configuración para obtener esos objetos.
 */
public abstract class Configuracion {

    private static Configuracion instancia;

    private final SceneManager sceneManager = new SceneManager();
    private final ControladorGastos controladorGastos;
    private final ControladorAlertas controladorAlertas;
    private final ControladorCuentas controladorCuentas;
    private final ControladorImportacion controladorImportacion;

    protected Configuracion(GastoRepository gastos, CategoriaRepository categorias, AlertaRepository alertas,
            NotificacionRepository notificaciones, CuentaRepository cuentas, Transaccion transaccion) {
        controladorGastos = new ControladorGastos(gastos, categorias);
        controladorAlertas = new ControladorAlertas(alertas, notificaciones, gastos, categorias);
        controladorCuentas = new ControladorCuentas(cuentas, categorias);
        controladorImportacion = new ControladorImportacion(controladorGastos, controladorCuentas, transaccion);

        // Cada gasto nuevo hace que se comprueben las alertas (HU-16)
        controladorGastos.addGastoListener(controladorAlertas);
    }

    /**
     * Solo debe ser invocado desde App y AppConsola
     */
    static void setInstancia(Configuracion impl) {
        Configuracion.instancia = impl;
    }

    public static Configuracion getInstancia() {
        return Configuracion.instancia;
    }

    public SceneManager getSceneManager() {
        return sceneManager;
    }

    public ControladorGastos getControladorGastos() {
        return controladorGastos;
    }

    public ControladorAlertas getControladorAlertas() {
        return controladorAlertas;
    }

    public ControladorCuentas getControladorCuentas() {
        return controladorCuentas;
    }

    public ControladorImportacion getControladorImportacion() {
        return controladorImportacion;
    }

}
