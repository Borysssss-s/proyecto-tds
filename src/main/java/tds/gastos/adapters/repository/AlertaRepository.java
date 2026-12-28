package tds.gastos.adapters.repository;

import java.util.List;

import tds.gastos.negocio.modelo.Alerta;

/** Dónde se guardan las alertas (patrón Repositorio). El controlador no sabe si es SQLite o memoria. */
public interface AlertaRepository {

    /** Guarda una alerta nueva y le asigna su identificador. */
    void addAlerta(Alerta alerta);

    /** Borra la alerta. Devuelve true si existía y false si ya no existía. */
    boolean removeAlerta(long id);

    List<Alerta> getAlertas();
}
