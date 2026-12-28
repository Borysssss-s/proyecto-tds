package tds.gastos.negocio.controladores;

import tds.gastos.negocio.modelo.Gasto;

/**
 * Quien quiera enterarse de los cambios en los gastos (patrón Observer). Las alertas lo usan para comprobar
 * sus límites sin que el controlador de gastos sepa que existen.
 */
public interface GastoListener {

    void gastoRegistrado(Gasto gasto);

    /** {@code antes} y {@code despues} son el mismo gasto, con los datos viejos y con los nuevos. */
    void gastoModificado(Gasto antes, Gasto despues);
}
