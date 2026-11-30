package tds.gastos;

import tds.gastos.negocio.controladores.ControladorGastos;

/** Configuración para las pruebas de las ventanas: usa el controlador que le pase la prueba. */
public class ConfiguracionPrueba extends Configuracion {

    private final ControladorGastos controlador;

    private ConfiguracionPrueba(ControladorGastos controlador) {
        this.controlador = controlador;
    }

    public static void instalar(ControladorGastos controlador) {
        Configuracion.setInstancia(new ConfiguracionPrueba(controlador));
    }

    @Override
    public ControladorGastos getControladorGastos() {
        return controlador;
    }
}
