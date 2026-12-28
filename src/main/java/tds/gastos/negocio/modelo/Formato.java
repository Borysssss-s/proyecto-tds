package tds.gastos.negocio.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Cómo se escriben y se leen los importes y las fechas en toda la aplicación. La ventana y la
 * línea de comandos usan los mismos métodos, así aceptan lo mismo y muestran lo mismo.
 */
public final class Formato {

    public static final Locale ES = Locale.forLanguageTag("es-ES");

    /** STRICT con "uuuu": el 31/02 se rechaza en vez de convertirse en el 28/02. */
    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FECHA_SALIDA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** 12 · 12,5 · 12.50 */
    private static final Pattern SIN_MILES = Pattern.compile("-?\\d+([.,]\\d{1,2})?");
    /** 1.500 · 1.500,25 */
    private static final Pattern CON_MILES = Pattern.compile("-?\\d{1,3}(\\.\\d{3})+(,\\d{1,2})?");

    private Formato() {
    }

    /** 1234.5 se escribe "1.234,50 €". */
    public static String euros(BigDecimal importe) {
        return String.format(ES, "%,.2f €", importe);
    }

    /** Sin ceros sobrantes: 40, 33,5. */
    public static String numero(BigDecimal numero) {
        return numero.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    public static String fecha(LocalDate fecha) {
        return fecha.format(FECHA_SALIDA);
    }

    /**
     * Lee un importe escrito por el usuario, con coma o con punto decimal.
     *
     * @throws DatoInvalidoException si no es un número o tiene más de dos decimales
     */
    public static BigDecimal leerImporte(String texto) {
        String limpio = texto == null ? "" : texto.replace("€", "").strip();
        if (limpio.isEmpty()) {
            throw new DatoInvalidoException("importe", "El importe es obligatorio");
        }
        if (CON_MILES.matcher(limpio).matches()) {
            return new BigDecimal(limpio.replace(".", "").replace(',', '.'));
        }
        if (SIN_MILES.matcher(limpio).matches()) {
            return new BigDecimal(limpio.replace(',', '.'));
        }
        throw new DatoInvalidoException("importe",
                "\"" + limpio + "\" no es un importe. Escríbelo como 12 o 12,50");
    }

    /**
     * Lee un porcentaje escrito por el usuario, con o sin el símbolo %.
     *
     * @throws DatoInvalidoException si no es un número o tiene más de dos decimales
     */
    public static BigDecimal leerPorcentaje(String texto) {
        String limpio = texto == null ? "" : texto.replace("%", "").strip();
        if (!SIN_MILES.matcher(limpio).matches()) {
            throw new DatoInvalidoException("porcentajes",
                    "\"" + limpio + "\" no es un porcentaje. Escríbelo como 40 o 33,5");
        }
        return new BigDecimal(limpio.replace(',', '.'));
    }

    /**
     * Lee una fecha escrita como día/mes/año.
     *
     * @throws DatoInvalidoException si no es una fecha o no existe
     */
    public static LocalDate leerFecha(String texto) {
        String limpio = texto == null ? "" : texto.strip();
        if (limpio.isEmpty()) {
            throw new DatoInvalidoException("fecha", "La fecha es obligatoria");
        }
        try {
            return LocalDate.parse(limpio, FECHA);
        } catch (DateTimeParseException e) {
            throw new DatoInvalidoException("fecha", "\"" + limpio + "\" no es una fecha. Escríbela como 28/12/2026");
        }
    }
}
