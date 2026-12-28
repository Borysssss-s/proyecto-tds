package tds.gastos.adapters.importacion;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Un gasto leído de un fichero externo, todavía sin convertir en un gasto de la aplicación.
 *
 * Es el formato común al que cada adaptador traduce su fichero: así el resto de la
 * aplicación no sabe de columnas ni de formatos de fecha.
 *
 * @param linea     número de línea en el fichero, para poder avisar de ella
 * @param cuenta    "Personal" o el nombre de una cuenta compartida
 * @param categoria nombre de la categoría; si no existe, se crea al importar
 * @param pagador   quién pagó (en el CSV del banco, "Me" es el propio usuario)
 */
public record GastoImportado(int linea, LocalDateTime fecha, String cuenta, String categoria,
                             String descripcion, String pagador, BigDecimal importe) {

    public static final String CUENTA_PERSONAL = "Personal";

    public GastoImportado {
        Objects.requireNonNull(fecha);
        Objects.requireNonNull(cuenta);
        Objects.requireNonNull(categoria);
        Objects.requireNonNull(descripcion);
        Objects.requireNonNull(pagador);
        Objects.requireNonNull(importe);
    }

    public boolean esPersonal() {
        return CUENTA_PERSONAL.equalsIgnoreCase(cuenta);
    }
}
