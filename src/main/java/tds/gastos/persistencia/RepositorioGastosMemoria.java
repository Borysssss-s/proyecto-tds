package tds.gastos.persistencia;

import java.util.ArrayList;
import java.util.List;

import tds.gastos.dominio.Gasto;

/**
 * Gastos en memoria, para las pruebas y para arrancar la aplicación mientras no esté
 * el repositorio JDBC de gastos del bloque B1. Al cerrar la aplicación se pierden.
 */
public class RepositorioGastosMemoria implements RepositorioGastos {

    private final List<Gasto> gastos = new ArrayList<>();
    private long siguienteId = 1;

    public void guardar(Gasto gasto) {
        gasto.setId(siguienteId++);
        gastos.add(gasto);
    }

    @Override
    public List<Gasto> getGastos() {
        return List.copyOf(gastos);
    }
}
