package tds.gastos.adapters.repository.impl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;

/*
 *  Representa el fichero SQLite compartido por los repositorios y define sus tablas.
 *  
 *  Se abre una conexión por operación. Con un fichero local es barato y evita conexiones largas que
 *  bloqueen la base de datos mientras la usan a la vez la ventana y la línea de comandos (HU-06).
 */
public class BaseDatosSQLite {
	
	/* Una opearción contra la base de datos. ejecutar se encarga de abrir y cerrar la conexión. */
	@FunctionalInterface
	interface Operacion<T> {
		T ejecutar(Connection conexion) throws SQLException;
	}
	
	/* La clave de la categoría es única. */
	private static final String TABLA_CATEGORIA = """
			CREATE TABLE IF NOT EXISTS categoria (
				id INTEGER PRIMARY KEY AUTOINCREMENT,
				nombre TEXT NOT NULL,
				clave TEXT NOT NULL UNIQUE,
				predefinida INTEGER NOT NULL
			)""";
	
	/*  El importe va como TEXT para no perder exactitud y la fecha como texto ("2026-12-24"), que además
	 *  se ordena bien. AUTOINCREMENT evita reutilizar el id de un gasto borrado: si la ventana aún muestra
	 *  un gasto que se borró desde la consola, no puede acabar apuntando a otro distinto.
	 */
	private static final String TABLA_GASTO = """
			CREATE TABLE IF NOT EXISTS gasto (
				id INTEGER PRIMARY KEY AUTOINCREMENT,
				importe TEXT NOT NULL,
				fecha TEXT NOT NULL,
				categoria_clave TEXT NOT NULL REFERENCES categoria(clave),
				descripcion TEXT NOT NULL
			)""";
	
	private final String url;
	
	/* fichero: ruta de la base de datos. Si no existe, se crea. */
	public BaseDatosSQLite(Path fichero) {
		Path ruta = fichero.toAbsolutePath();
		
		try {
			Files.createDirectories(ruta.getParent());
			
		} catch (IOException e) {
			throw new ErrorPersistenciaException("No se pudo crear la carpeta de la base de datos: " + ruta.getParent(), e);
		}
		
		this.url = "jdbc:sqlite:" + ruta;
		crearTablas();
	}
	
	/*  Abre una conexión, ejecuta la operación y la cierra. Cualquier SQLException se convierte en
	 *  ErrorPersistenciaException con el mensaje indicado.
	 */
	<T> T ejecutar(String errorSiFalla, Operacion<T> operacion) {
		try (Connection conexion = abrirConexion()) {
			return operacion.ejecutar(conexion);
			
		} catch (SQLException e) {
			throw new ErrorPersistenciaException(errorSiFalla, e);
		}
	}
	
	/* 
	 *  Estos dos ajustes solo valen para la conexión que se abre, asó que hay que repetirlos en cada una:
	 *  - foreign_keys: SQLite no comprueba las claves foráneas si no se activa.
	 *  - busy_timeout: Si otro proceso tiene la base de datos bloqueada, espera hasta 5 s en vez de fallar
	 *  enseguida.
	 */
	private Connection abrirConexion() throws SQLException {
		Connection conexion = DriverManager.getConnection(url);
		try (Statement sentencia = conexion.createStatement()) {
			sentencia.execute("PRAGMA foreign_keys = ON");
			sentencia.execute("PRAGMA busy_timeout = 5000");
	
		} catch (SQLException e) {
			conexion.close();
			throw e;
		}
		
		return conexion;
	}
	
	/* Las tablas de cada repositorio se añaden aquí. */
	private void crearTablas() {
		ejecutar("No se pudo preparar la base de datos", conexion -> {
			try (Statement sentencia = conexion.createStatement()) {
				sentencia.execute(TABLA_CATEGORIA);
				sentencia.execute(TABLA_GASTO);
			}
			
			return null; // No hay resultado que devolver.
		});
	}
}
