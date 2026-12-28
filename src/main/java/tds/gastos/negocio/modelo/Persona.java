package tds.gastos.negocio.modelo;

/**
 * Una persona de una cuenta compartida. El enunciado la representa con un simple nombre.
 * Al ser un record, dos personas con el mismo nombre son iguales.
 */
public record Persona(String nombre) {

    /** @throws DatoInvalidoException si el nombre está vacío */
    public Persona {
        if (nombre == null || nombre.isBlank()) {
            throw new DatoInvalidoException("personas", "El nombre de la persona no puede estar vacío");
        }
        nombre = nombre.strip();
    }

    @Override
    public String toString() {
        return nombre;
    }
}
