package tds.gastos.adapters.repository;

import java.util.List;

import tds.gastos.negocio.modelo.Notificacion;

/** Historial de notificaciones (patrón Repositorio). Es independiente de las alertas. */
public interface NotificacionRepository {

    /** Guarda una notificación nueva y le asigna su identificador. */
    void addNotificacion(Notificacion notificacion);

    /** Guarda los cambios de una notificación ya guardada (por ahora, que está leída). */
    boolean updateNotificacion(Notificacion notificacion);

    /** De la más reciente a la más antigua. */
    List<Notificacion> getNotificaciones();
}
