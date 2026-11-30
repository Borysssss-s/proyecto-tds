package tds.gastos.persistencia;

/**
 * Fallo al leer o escribir en la base de datos.
 *
 * Envuelve la {@link java.sql.SQLException} para que el controlador y la vista no dependan de JDBC.
 */
public class ErrorPersistencia extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ErrorPersistencia(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
