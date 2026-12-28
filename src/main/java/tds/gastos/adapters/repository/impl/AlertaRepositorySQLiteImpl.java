package tds.gastos.adapters.repository.impl;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import tds.gastos.adapters.repository.AlertaRepository;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.PeriodoAlerta;

/**
 * Alertas en SQLite.
 *
 * El límite se guarda como texto para no perder precisión, el periodo por su nombre
 * ("semanal", "mensual") y la categoría por su clave, o NULL si la alerta cuenta todas.
 * La categoría tiene que estar ya guardada: lo comprueba la clave foránea.
 */
public class AlertaRepositorySQLiteImpl implements AlertaRepository {

    private static final String INSERTAR = "INSERT INTO alerta (limite, periodo, categoria_clave) VALUES (?, ?, ?)";

    private static final String ELIMINAR = "DELETE FROM alerta WHERE id = ?";

    // LEFT JOIN: las alertas de todas las categorías no tienen fila en la tabla categoria
    private static final String SELECCIONAR_TODAS = """
            SELECT a.id, a.limite, a.periodo, c.nombre, c.predefinida
            FROM alerta a LEFT JOIN categoria c ON c.clave = a.categoria_clave
            ORDER BY a.id""";

    private final BaseDatosSQLite baseDatos;

    public AlertaRepositorySQLiteImpl(BaseDatosSQLite baseDatos) {
        this.baseDatos = Objects.requireNonNull(baseDatos);
    }

    @Override
    public void addAlerta(Alerta alerta) {
        long id = baseDatos.ejecutar("No se pudo guardar la alerta", conexion -> {
            try (PreparedStatement sentencia = conexion.prepareStatement(INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
                sentencia.setString(1, alerta.getLimite().toPlainString());
                sentencia.setString(2, alerta.getPeriodo().getNombre());
                sentencia.setString(3, alerta.getCategoria().map(Categoria::getClave).orElse(null));
                sentencia.executeUpdate();
                try (ResultSet claves = sentencia.getGeneratedKeys()) {
                    if (!claves.next()) {
                        throw new SQLException("La base de datos no ha devuelto el id de la alerta");
                    }
                    return claves.getLong(1);
                }
            }
        });
        alerta.setId(id);
    }

    @Override
    public boolean removeAlerta(long id) {
        return baseDatos.ejecutar("No se pudo borrar la alerta", conexion -> {
            try (PreparedStatement sentencia = conexion.prepareStatement(ELIMINAR)) {
                sentencia.setLong(1, id);
                return sentencia.executeUpdate() > 0;
            }
        });
    }

    @Override
    public List<Alerta> getAlertas() {
        return baseDatos.ejecutar("No se pudieron leer las alertas", conexion -> {
            try (PreparedStatement sentencia = conexion.prepareStatement(SELECCIONAR_TODAS);
                    ResultSet filas = sentencia.executeQuery()) {
                List<Alerta> alertas = new ArrayList<>();
                while (filas.next()) {
                    alertas.add(leerAlerta(filas));
                }
                return alertas;
            }
        });
    }

    private static Alerta leerAlerta(ResultSet fila) throws SQLException {
        String nombre = fila.getString("nombre");
        Categoria categoria = nombre == null ? null : new Categoria(nombre, fila.getBoolean("predefinida"));
        Alerta alerta = new Alerta(new BigDecimal(fila.getString("limite")),
                PeriodoAlerta.porNombre(fila.getString("periodo")), categoria);
        alerta.setId(fila.getLong("id"));
        return alerta;
    }
}
