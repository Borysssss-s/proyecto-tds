package tds.gastos.adapters.repository.impl;

import static com.google.common.base.Preconditions.checkNotNull;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import tds.gastos.adapters.repository.CategoriaRepository;
import tds.gastos.negocio.modelo.Categoria;

/*
 *  Implementación de CategoriaRepository con JDBC y SQLite.
 */
public class CategoriaRepositorySQLiteImpl implements CategoriaRepository {
	
	/* ON CONFLICT ... DO NOTHING: si la clave ya existe no inserta nada, y executeUpdate devuelve 0. */
	private static final String INSERTAR = """
			INSERT INTO categoria (nombre, clave, predefinida) VALUES (?, ?, ?)
			ON CONFLICT(clave) DO NOTHING""";
	
	private static final String SELECCIONAR_TODAS = "SELECT nombre, predefinida FROM categoria ORDER BY id";
	
	private final BaseDatosSQLite baseDatos;
	
	public CategoriaRepositorySQLiteImpl(BaseDatosSQLite baseDatos) {
		this.baseDatos = checkNotNull(baseDatos);
	}
	
	@Override
	public boolean addCategoria(Categoria categoria) {
		checkNotNull(categoria, "categoria");
		
		return baseDatos.ejecutar("No se pudo guardar la categoría", conexion -> {
			try (PreparedStatement sentencia = conexion.prepareStatement(INSERTAR)) {
				sentencia.setString(1, categoria.getNombre());
				sentencia.setString(2, categoria.getClave());
				sentencia.setBoolean(3, categoria.isPredefinida());
				return sentencia.executeUpdate() > 0;
			}
		});
	}
	
	@Override
	public List<Categoria> getCategorias() {
		return baseDatos.ejecutar("No se pudieron leer las categorías", conexion -> {
			try (PreparedStatement sentencia = conexion.prepareStatement(SELECCIONAR_TODAS);
					ResultSet filas = sentencia.executeQuery()) {
				List<Categoria> categorias = new ArrayList<>();
				while (filas.next()) {
					categorias.add(new Categoria(filas.getString("nombre"), filas.getBoolean("predefinida")));
				}
				return categorias;
			}
		});
	}
}
