package tds.gastos.persistencia;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import tds.gastos.dominio.Alerta;
import tds.gastos.dominio.Categoria;
import tds.gastos.dominio.PeriodoAlerta;

/**
 * Alertas en SQLite.
 *
 * El límite se guarda como texto para no perder precisión, el periodo por su nombre
 * ("semanal", "mensual") y la categoría por su nombre, o NULL si la alerta cuenta todas.
 */
public class RepositorioAlertasJDBC implements RepositorioAlertas {

    private final BaseDatos bd;

    public RepositorioAlertasJDBC(BaseDatos bd) {
        this.bd = Objects.requireNonNull(bd);
    }

    @Override
    public void guardar(Alerta alerta) {
        String sql = "INSERT INTO alertas (limite, periodo, categoria) VALUES (?, ?, ?)";
        try (Connection c = bd.conectar();
                PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, alerta.getLimite().toPlainString());
            ps.setString(2, alerta.getPeriodo().getNombre());
            ps.setString(3, alerta.getCategoria().map(Categoria::getNombre).orElse(null));
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                alerta.setId(claves.getLong(1));
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("No se pudo guardar la alerta", e);
        }
    }

    @Override
    public void borrar(Alerta alerta) {
        try (Connection c = bd.conectar();
                PreparedStatement ps = c.prepareStatement("DELETE FROM alertas WHERE id = ?")) {
            ps.setLong(1, alerta.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErrorPersistencia("No se pudo borrar la alerta", e);
        }
    }

    @Override
    public List<Alerta> getAlertas() {
        List<Alerta> alertas = new ArrayList<>();
        try (Connection c = bd.conectar();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT id, limite, periodo, categoria FROM alertas ORDER BY id");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String categoria = rs.getString("categoria");
                Alerta alerta = new Alerta(new BigDecimal(rs.getString("limite")),
                        PeriodoAlerta.porNombre(rs.getString("periodo")),
                        categoria == null ? null : Categoria.crear(categoria));
                alerta.setId(rs.getLong("id"));
                alertas.add(alerta);
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("No se pudieron leer las alertas", e);
        }
        return alertas;
    }
}
