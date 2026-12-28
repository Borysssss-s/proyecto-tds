package tds.gastos.negocio.modelo;

/*
 *  Un dato introducido por el usuario no es válido (importe vacío, categoría repetida...).
 * 
 *  Lleva el campo incorrecto, para que la vista pueda señalar cuál es (HU-01, criterio 2).
 */
public class DatoInvalidoException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
	private final String campo;
	
	/* campo: nombre del dato incorrecto (por ejemplo "importe");
	*  mensaje: explicación para el usuario
	*/
	public DatoInvalidoException(String campo, String mensaje) {
		super(mensaje);
		this.campo = campo;
	}
	
	public String getCampo() {
		return campo;
	}
}
