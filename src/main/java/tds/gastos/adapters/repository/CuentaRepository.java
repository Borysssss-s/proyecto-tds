package tds.gastos.adapters.repository;

import java.util.List;
import java.util.Optional;

import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.GastoCompartido;

/**
 * Dónde se guardan las cuentas compartidas y sus gastos (patrón Repositorio).
 * Las cuentas que devuelve ya llevan todos sus gastos.
 */
public interface CuentaRepository {

    /** Guarda una cuenta nueva y la devuelve con su id. Precondición: no hay otra con ese nombre. */
    CuentaCompartida addCuenta(CuentaCompartida cuenta);

    /** Todas las cuentas, en el orden en que se crearon. */
    List<CuentaCompartida> getCuentas();

    default Optional<CuentaCompartida> findById(long id) {
        return getCuentas().stream().filter(c -> c.getId() == id).findFirst();
    }

    /** Busca por nombre, sin distinguir mayúsculas. */
    default Optional<CuentaCompartida> findByNombre(String nombre) {
        return getCuentas().stream().filter(c -> c.getNombre().equalsIgnoreCase(nombre.strip())).findFirst();
    }

    /** Guarda un gasto nuevo de esa cuenta y lo devuelve con su id. Precondición: el pagador es de la cuenta. */
    GastoCompartido addGasto(long idCuenta, GastoCompartido gasto);

    /** Sustituye el gasto guardado que tiene el mismo id. Devuelve false si ya no existe. */
    boolean updateGasto(GastoCompartido gasto);

    /** Devuelve true si existía y false si ya no existía. */
    boolean removeGasto(long idGasto);
}
