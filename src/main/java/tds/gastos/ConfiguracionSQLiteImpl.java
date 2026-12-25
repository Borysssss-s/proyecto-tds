package tds.gastos;

import tds.gastos.negocio.controladores.ControladorGastos;

public class ConfiguracionSQLiteImpl extends Configuracion {

    private final ControladorGastos controlador;

    public ConfiguracionSQLiteImpl() {
        // TODO: pasar aquí las implementaciones JDBC de los repositorios cuando existan
        this.controlador = new ControladorGastos();
    }

    @Override
    public ControladorGastos getControladorGastos() {
        return controlador;
    }

}
