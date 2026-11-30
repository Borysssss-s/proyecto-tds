package tds.gastos.persistencia;

import java.util.List;

import tds.gastos.dominio.Alerta;

/** Dónde se guardan las alertas (patrón Repositorio). El controlador no sabe si es JDBC o memoria. */
public interface RepositorioAlertas {

    /** Guarda una alerta nueva y le asigna su identificador. */
    void guardar(Alerta alerta);

    void borrar(Alerta alerta);

    List<Alerta> getAlertas();
}
