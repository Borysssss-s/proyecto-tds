package tds.gastos.adapters.repository.impl;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import tds.gastos.adapters.repository.GastoRepository;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Gasto;

/*
 *  Implementación de GastoRepository con JDBC y SQLite.
 *  
 *  Precondición que comprueba la base de datos: la categoría del gasto debe estar ya guardada en
 *  CategoriaRepository; si no, la clave foránea falla y se lanza ErrorPersistenciaException.
 */
public class GastoRepositorySQLiteImpl implements GastoRepository {
	
	private static final String INSERTAR = """
			INSERT INTO gasto (importe, fecha, categoria_clave, descripcion) VALUES (?, ?, ?, ?)
			""";
	
	private static final String ACTUALIZAR = """
			UPDATE gasto SET importe = ?, fecha = ?, categoria_clave = ?, descripcion = ? WHERE id = ?
			""";
	
	private static final String ELIMINAR = "DELETE FROM gasto WHERE id = ?";
	
	private static final String SELECCIONAR = """
			SELECT g.id, g.importe, g.fecha, g.descripcion, c.nombre, c.predefinida
			FROM gasto g JOIN categoria c ON c.clave = g.categoria_clave
			""";
	
	private static final String SELECCIONAR_POR_ID = SELECCIONAR + " WHERE g.id = ?";
	
	private static final String SELECCIONAR_TODOS = SELECCIONAR + " ORDER BY g.id";
	
	private final BaseDatosSQLite baseDatos;
	
	public GastoRepositorySQLiteImpl(BaseDatosSQLite baseDatos) {
		this.baseDatos = checkNotNull(baseDatos);
	}
	
	@Override
	public Gasto addGasto(Gasto gasto) {
		checkNotNull(gasto, "gasto");
		checkArgument(gasto.getId() == Gasto.SIN_GUARDAR, "El gasto ya está guardado (id %s)", gasto.getId());
		
		return baseDatos.ejecutar("No se pudo guardar el gasto", conexion -> {
			try (PreparedStatement sentencia = conexion.prepareStatement(INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
				rellenarDatos(sentencia, gasto);
				sentencia.executeUpdate();
				try (ResultSet claves = sentencia.getGeneratedKeys()) {
					if (!claves.next()) {
						throw new SQLException("La base de datos no ha devuelto el id del gasto");
					}
					
					return gasto.conId(claves.getLong(1));
				}
			}
			
		});
	}
	
	@Override
	public boolean updateGasto(Gasto gasto) {
		checkNotNull(gasto, "gasto");
		checkArgument(gasto.getId() != Gasto.SIN_GUARDAR, "No se puede actualizar un gasto que no se ha guardado");
		
		return baseDatos.ejecutar("No se pudo actualizar el gasto", conexion -> {
			try (PreparedStatement sentencia = conexion.prepareStatement(ACTUALIZAR)) {
				rellenarDatos(sentencia, gasto);
				sentencia.setLong(5, gasto.getId());
				return sentencia.executeUpdate() > 0;
			}
		});
	}
	
	@Override
	public boolean removeGasto(long id) {
		return baseDatos.ejecutar("No se pudo borrar el gasto", conexion -> {
			try (PreparedStatement sentencia = conexion.prepareStatement(ELIMINAR)) {
				sentencia.setLong(1, id);
				return sentencia.executeUpdate() > 0;
			}
		});
	}
	
	@Override
	public Optional<Gasto> findById(long id) {
		return baseDatos.ejecutar("No se pudo leer el gasto", conexion -> {
			try (PreparedStatement sentencia = conexion.prepareStatement(SELECCIONAR_POR_ID)) {
				sentencia.setLong(1, id);
				
				try (ResultSet filas = sentencia.executeQuery()) {
					return filas.next() ? Optional.of(leerGasto(filas)) : Optional.<Gasto>empty();
				}
			}
		});
	}
	
	@Override
	public List<Gasto> getGastos() {
		return baseDatos.ejecutar("No se pudieron leer los gastos", conexion -> {
			try (PreparedStatement sentencia = conexion.prepareStatement(SELECCIONAR_TODOS);
				 ResultSet filas = sentencia.executeQuery()) {
				List<Gasto> gastos = new ArrayList<>();
				while (filas.next()) {
					gastos.add(leerGasto(filas));
				}
				
				return gastos;
			}
		});
	}
	
	/* Los cuatro datos que se guardan igual al insertar y al actualizar (el id se pone aparte). */
	private static void rellenarDatos(PreparedStatement sentencia, Gasto gasto) throws SQLException {
		sentencia.setString(1, gasto.getImporte().toPlainString());
		sentencia.setString(2, gasto.getFecha().toString());
		sentencia.setString(3, gasto.getCategoria().getClave());
		sentencia.setString(4, gasto.getDescripcion());
	}
	
	private static Gasto leerGasto(ResultSet fila) throws SQLException {
		Categoria categoria = new Categoria(fila.getString("nombre"), fila.getBoolean("predefinida"));
		
		return new Gasto(fila.getLong("id"),
						 new BigDecimal(fila.getString("importe")),
						 LocalDate.parse(fila.getString("fecha")),
						 categoria,
						 fila.getString("descripcion"));
	}
	
}
