package tds.gastos.adapters.repository.impl;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import tds.gastos.adapters.repository.NotificacionRepository;
import tds.gastos.negocio.modelo.Notificacion;

/** Historial de notificaciones en memoria, para probar sin base de datos. */
public class NotificacionRepositoryMemoryImpl implements NotificacionRepository {

    private static final Comparator<Notificacion> MAS_RECIENTES_PRIMERO =
            Comparator.comparing(Notificacion::getFecha).thenComparing(Notificacion::getId).reversed();

    private final Map<Long, Notificacion> notificaciones = new TreeMap<>();
    private long ultimoId = 0;

    @Override
    public void addNotificacion(Notificacion notificacion) {
        notificacion.setId(++ultimoId);
        notificaciones.put(notificacion.getId(), notificacion);
    }

    @Override
    public boolean updateNotificacion(Notificacion notificacion) {
        return notificaciones.replace(notificacion.getId(), notificacion) != null;
    }

    @Override
    public List<Notificacion> getNotificaciones() {
        return notificaciones.values().stream().sorted(MAS_RECIENTES_PRIMERO).toList();
    }
}
