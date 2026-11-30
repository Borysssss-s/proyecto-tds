package tds.gastos.persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import tds.gastos.dominio.Notificacion;

/** Historial de notificaciones en SQLite. La fecha se guarda en formato ISO (2026-12-01T10:15:30). */
public class RepositorioNotificacionesJDBC implements RepositorioNotificaciones {

    private final BaseDatos bd;

    public RepositorioNotificacionesJDBC(BaseDatos bd) {
        this.bd = Objects.requireNonNull(bd);
    }

    @Override
    public void guardar(Notificacion notificacion) {
        String sql = "INSERT INTO notificaciones (fecha, mensaje, leida) VALUES (?, ?, ?)";
        try (Connection c = bd.conectar();
                PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, notificacion.getFecha().toString());
            ps.setString(2, notificacion.getMensaje());
            ps.setInt(3, notificacion.isLeida() ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                notificacion.setId(claves.getLong(1));
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("No se pudo guardar la notificación", e);
        }
    }

    @Override
    public void actualizar(Notificacion notificacion) {
        try (Connection c = bd.conectar();
                PreparedStatement ps = c.prepareStatement("UPDATE notificaciones SET leida = ? WHERE id = ?")) {
            ps.setInt(1, notificacion.isLeida() ? 1 : 0);
            ps.setLong(2, notificacion.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErrorPersistencia("No se pudo actualizar la notificación", e);
        }
    }

    @Override
    public List<Notificacion> getNotificaciones() {
        List<Notificacion> notificaciones = new ArrayList<>();
        try (Connection c = bd.conectar();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT id, fecha, mensaje, leida FROM notificaciones ORDER BY fecha DESC, id DESC");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Notificacion n = new Notificacion(LocalDateTime.parse(rs.getString("fecha")),
                        rs.getString("mensaje"), rs.getInt("leida") == 1);
                n.setId(rs.getLong("id"));
                notificaciones.add(n);
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("No se pudieron leer las notificaciones", e);
        }
        return notificaciones;
    }
}
