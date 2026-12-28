package tds.gastos.negocio.modelo;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;

/**
 * Cómo se reparte un gasto entre las personas de una cuenta compartida (patrón Estrategia).
 *
 * La cuenta no sabe repartir: le pregunta a su política qué parte le toca a cada persona.
 * Así no hacen falta dos clases de cuenta, y un reparto nuevo es solo una clase más.
 */
public interface PoliticaReparto {

    /** Precisión de las cuentas intermedias; los céntimos los ajusta la cuenta. */
    MathContext PRECISION = MathContext.DECIMAL64;

    /**
     * Parte exacta del importe, sin redondear a céntimos, que le toca pagar a la persona.
     *
     * @param personas todas las personas de la cuenta
     */
    BigDecimal getParte(Persona persona, BigDecimal importe, List<Persona> personas);

    /**
     * Comprueba que la política sirve para esas personas. La cuenta la llama al crearse.
     *
     * @throws DatoInvalidoException si no sirve
     */
    default void comprobar(List<Persona> personas) {
        // Por defecto, cualquier lista de personas vale
    }

    /** Cómo se reparte, para mostrarlo al usuario. */
    String describir(List<Persona> personas);
}
