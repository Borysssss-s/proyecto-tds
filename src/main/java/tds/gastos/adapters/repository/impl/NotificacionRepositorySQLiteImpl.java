package tds.gastos.adapters.repository.impl;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import tds.gastos.adapters.repository.NotificacionRepository;
import tds.gastos.negocio.modelo.Notificacion;

/** Historial de notificaciones en SQLite. La fecha se guarda en formato ISO (2026-12-01T10:15:30). */
public class NotificacionRepositorySQLiteImpl implements NotificacionRepository {

    private static final String INSERTAR = "INSERT INTO notificacion (fecha, mensaje, leida) VALUES (?, ?, ?)";

    private static final String ACTUALIZAR = "UPDATE notificacion SET leida = ? WHERE id = ?";

    private static final String SELECCIONAR_TODAS =
            "SELECT id, fecha, mensaje, leida FROM notificacion ORDER BY fecha DESC, id DESC";

    private final BaseDatosSQLite baseDatos;

    public NotificacionRepositorySQLiteImpl(BaseDatosSQLite baseDatos) {
        this.baseDatos = Objects.requireNonNull(baseDatos);
    }

    @Override
    public void addNotificacion(Notificacion notificacion) {
        long id = baseDatos.ejecutar("No se pudo guardar la notificación", conexion -> {
            try (PreparedStatement sentencia = conexion.prepareStatement(INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
                sentencia.setString(1, notificacion.getFecha().toString());
                sentencia.setString(2, notificacion.getMensaje());
                sentencia.setBoolean(3, notificacion.isLeida());
                sentencia.executeUpdate();
                try (ResultSet claves = sentencia.getGeneratedKeys()) {
                    if (!claves.next()) {
                        throw new SQLException("La base de datos no ha devuelto el id de la notificación");
                    }
                    return claves.getLong(1);
                }
            }
        });
        notificacion.setId(id);
    }

    @Override
    public boolean updateNotificacion(Notificacion notificacion) {
        return baseDatos.ejecutar("No se pudo actualizar la notificación", conexion -> {
            try (PreparedStatement sentencia = conexion.prepareStatement(ACTUALIZAR)) {
                sentencia.setBoolean(1, notificacion.isLeida());
                sentencia.setLong(2, notificacion.getId());
                return sentencia.executeUpdate() > 0;
            }
        });
    }

    @Override
    public List<Notificacion> getNotificaciones() {
        return baseDatos.ejecutar("No se pudieron leer las notificaciones", conexion -> {
            try (PreparedStatement sentencia = conexion.prepareStatement(SELECCIONAR_TODAS);
                    ResultSet filas = sentencia.executeQuery()) {
                List<Notificacion> notificaciones = new ArrayList<>();
                while (filas.next()) {
                    Notificacion n = new Notificacion(LocalDateTime.parse(filas.getString("fecha")),
                            filas.getString("mensaje"), filas.getBoolean("leida"));
                    n.setId(filas.getLong("id"));
                    notificaciones.add(n);
                }
                return notificaciones;
            }
        });
    }
}
