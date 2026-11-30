package tds.gastos.persistencia;

import java.util.List;

import tds.gastos.dominio.Gasto;

/**
 * Dónde se guardan los gastos (patrón Repositorio).
 *
 * El bloque B2 (consulta y alertas) solo necesita leerlos. Registrar, modificar y borrar
 * gastos, y su implementación JDBC, son del bloque B1 (HU-01 a HU-06).
 */
public interface RepositorioGastos {

    List<Gasto> getGastos();
}
