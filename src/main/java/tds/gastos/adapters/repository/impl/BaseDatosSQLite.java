package tds.gastos.adapters.repository.impl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import tds.gastos.adapters.repository.Transaccion;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;

/*
 *  Representa el fichero SQLite compartido por los repositorios y define sus tablas.
 *  
 *  Se abre una conexión por operación. Con un fichero local es barato y evita conexiones largas que
 *  bloqueen la base de datos mientras la usan a la vez la ventana y la línea de comandos (HU-06).
 */
public class BaseDatosSQLite implements Transaccion {
	
	/* Una operación contra la base de datos. ejecutar se encarga de abrir y cerrar la conexión. */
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
	
	/* categoria_clave NULL: la alerta cuenta los gastos de todas las categorías. */
	private static final String TABLA_ALERTA = """
			CREATE TABLE IF NOT EXISTS alerta (
				id INTEGER PRIMARY KEY AUTOINCREMENT,
				limite TEXT NOT NULL,
				periodo TEXT NOT NULL,
				categoria_clave TEXT REFERENCES categoria(clave)
			)""";
	
	/* No apunta a la alerta: si se borra la alerta, el historial se conserva (HU-18). */
	private static final String TABLA_NOTIFICACION = """
			CREATE TABLE IF NOT EXISTS notificacion (
				id INTEGER PRIMARY KEY AUTOINCREMENT,
				fecha TEXT NOT NULL,
				mensaje TEXT NOT NULL,
				leida INTEGER NOT NULL
			)""";
	
	private static final String TABLA_CUENTA = """
			CREATE TABLE IF NOT EXISTS cuenta (
				id INTEGER PRIMARY KEY AUTOINCREMENT,
				nombre TEXT NOT NULL,
				clave TEXT NOT NULL UNIQUE
			)""";
	
	/* porcentaje NULL: la cuenta se reparte a partes iguales. */
	private static final String TABLA_CUENTA_PERSONA = """
			CREATE TABLE IF NOT EXISTS cuenta_persona (
				cuenta_id INTEGER NOT NULL REFERENCES cuenta(id),
				posicion INTEGER NOT NULL,
				nombre TEXT NOT NULL,
				porcentaje TEXT,
				PRIMARY KEY (cuenta_id, nombre)
			)""";
	
	/* La clave foránea doble impide guardar un gasto pagado por alguien que no es de la cuenta. */
	private static final String TABLA_GASTO_COMPARTIDO = """
			CREATE TABLE IF NOT EXISTS gasto_compartido (
				id INTEGER PRIMARY KEY AUTOINCREMENT,
				cuenta_id INTEGER NOT NULL,
				importe TEXT NOT NULL,
				fecha TEXT NOT NULL,
				categoria_clave TEXT NOT NULL REFERENCES categoria(clave),
				descripcion TEXT NOT NULL,
				pagador TEXT NOT NULL,
				FOREIGN KEY (cuenta_id, pagador) REFERENCES cuenta_persona(cuenta_id, nombre)
			)""";
	
	private final String url;
	
	/* Conexión de la transacción que está abierta en este hilo, o null si no hay ninguna. */
	private final ThreadLocal<Connection> transaccionAbierta = new ThreadLocal<>();
	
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
	 *  Si hay una transacción abierta usa su conexión, y la cierra la transacción cuando acabe.
	 */
	<T> T ejecutar(String errorSiFalla, Operacion<T> operacion) {
		Connection deLaTransaccion = transaccionAbierta.get();
		
		try {
			if (deLaTransaccion != null) {
				return operacion.ejecutar(deLaTransaccion);
			}
			
			try (Connection conexion = abrirConexion()) {
				return operacion.ejecutar(conexion);
			}
			
		} catch (SQLException e) {
			throw new ErrorPersistenciaException(errorSiFalla, e);
		}
	}
	
	/*  Todas las operaciones de los repositorios que se hagan dentro van en la misma transacción JDBC:
	 *  si algo falla, rollback. Dentro de otra transacción, se une a ella.
	 */
	@Override
	public void ejecutarTodoONada(Runnable operaciones) {
		if (transaccionAbierta.get() != null) {
			operaciones.run();
			return;
		}
		
		try (Connection conexion = abrirConexion()) {
			conexion.setAutoCommit(false);
			transaccionAbierta.set(conexion);
			
			try {
				operaciones.run();
				conexion.commit();
				
			} catch (RuntimeException | SQLException e) {
				conexion.rollback();
				throw e;
				
			} finally {
				transaccionAbierta.remove();
			}
			
		} catch (SQLException e) {
			throw new ErrorPersistenciaException("No se pudieron guardar los cambios", e);
		}
	}
	
	/* Id que la base de datos ha asignado a la fila que se acaba de insertar con esa sentencia. */
	static long leerIdGenerado(PreparedStatement sentencia) throws SQLException {
		try (ResultSet claves = sentencia.getGeneratedKeys()) {
			if (!claves.next()) {
				throw new SQLException("La base de datos no ha devuelto el id");
			}
			
			return claves.getLong(1);
		}
	}
	
	/* 
	 *  Estos dos ajustes solo valen para la conexión que se abre, así que hay que repetirlos en cada una:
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
				sentencia.execute(TABLA_ALERTA);
				sentencia.execute(TABLA_NOTIFICACION);
				sentencia.execute(TABLA_CUENTA);
				sentencia.execute(TABLA_CUENTA_PERSONA);
				sentencia.execute(TABLA_GASTO_COMPARTIDO);
			}
			
			return null; // No hay resultado que devolver.
		});
	}
}
