package tds.gastos.adapters.repository.exceptions;

/*
 *  Ha fallado el almacenamiento
 *  Cada implementación de repositorio captura sus errores internos (SQLException...) y los convierte en esta,
 *  guardando el original como causa, para que el resto de la aplicación no dependa de java.sql.
 */
public class ErrorPersistenciaException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
	public ErrorPersistenciaException(String mensaje, Throwable causa) {
		super(mensaje, causa);
	}
}
