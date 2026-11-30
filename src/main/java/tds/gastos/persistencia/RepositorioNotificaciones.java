package tds.gastos.persistencia;

import java.util.List;

import tds.gastos.dominio.Notificacion;

/** Historial de notificaciones (patrón Repositorio). Es independiente de las alertas. */
public interface RepositorioNotificaciones {

    /** Guarda una notificación nueva y le asigna su identificador. */
    void guardar(Notificacion notificacion);

    /** Guarda los cambios de una notificación ya guardada (por ahora, que está leída). */
    void actualizar(Notificacion notificacion);

    List<Notificacion> getNotificaciones();
}
