package tds.gastos.adapters.importacion;

import java.util.List;

/** El fichero no se ha podido importar. Trae la lista de líneas que fallan y por qué. */
public class ErrorImportacion extends Exception {

    private static final long serialVersionUID = 1L;

    private final List<String> errores;

    public ErrorImportacion(List<String> errores) {
        super(String.join("\n", errores));
        this.errores = List.copyOf(errores);
    }

    public ErrorImportacion(String error) {
        this(List.of(error));
    }

    public List<String> getErrores() {
        return errores;
    }
}
