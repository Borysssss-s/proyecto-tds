package tds.gastos.adapters.importacion;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador para el CSV de la plataforma bancaria del ejemplo del enunciado:
 *
 * <pre>
 * Date,Account,Category,Subcategory,Note,Payer,Amount,Currency
 * 3/2/2022 10:11,Personal,con tarjeta,Comida,Desayuno en cafetería,Me,4.50,EUR
 * </pre>
 *
 * En este fichero "Category" es la forma de pago y "Subcategory" la categoría de verdad,
 * así que la categoría sale de "Subcategory" y la forma de pago se añade a la descripción.
 */
public class ImportadorCSVBanco implements Importador {

    static final String CABECERA = "Date,Account,Category,Subcategory,Note,Payer,Amount,Currency";
    private static final int COLUMNAS = 8;
    private static final DateTimeFormatter FORMATO_FECHA = 
            DateTimeFormatter.ofPattern("M/d/uuuu H:mm").withResolverStyle(ResolverStyle.STRICT);
    private static final String MONEDA = "EUR";

    @Override
    public boolean reconoce(String primeraLinea) {
        return CABECERA.equalsIgnoreCase(sinBom(primeraLinea).strip());
    }

    @Override
    public List<GastoImportado> importar(Path fichero) throws IOException, ErrorImportacion {
        List<String> lineas = Files.readAllLines(fichero, StandardCharsets.UTF_8);
        if (lineas.isEmpty() || !reconoce(lineas.get(0))) {
            throw new ErrorImportacion("La primera línea no es la cabecera del CSV del banco");
        }
        List<GastoImportado> gastos = new ArrayList<>();
        List<String> errores = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {
            String linea = lineas.get(i);
            if (linea.isBlank()) {
                continue;
            }
            try {
                gastos.add(leerLinea(i + 1, linea));
            } catch (IllegalArgumentException e) {
                errores.add("Línea " + (i + 1) + ": " + e.getMessage());
            }
        }
        if (!errores.isEmpty()) {
            throw new ErrorImportacion(errores);
        }
        return gastos;
    }

    private GastoImportado leerLinea(int numero, String linea) {
        List<String> campos = LectorCSV.separar(linea);
        if (campos.size() != COLUMNAS) {
            throw new IllegalArgumentException("tiene " + campos.size() + " columnas y deben ser " + COLUMNAS);
        }
        LocalDateTime fecha = leerFecha(campos.get(0));
        String cuenta = obligatorio(campos.get(1), "Account");
        String formaPago = campos.get(2);
        String categoria = obligatorio(campos.get(3), "Subcategory");
        String nota = campos.get(4);
        String pagador = obligatorio(campos.get(5), "Payer");
        BigDecimal importe = leerImporte(campos.get(6));
        if (!MONEDA.equalsIgnoreCase(campos.get(7))) {
            throw new IllegalArgumentException("la moneda " + campos.get(7) + " no está soportada");
        }
        String descripcion = formaPago.isEmpty() ? nota : nota + " (" + formaPago + ")";
        return new GastoImportado(numero, fecha, cuenta, categoria, descripcion, pagador, importe);
    }

    private static LocalDateTime leerFecha(String texto) {
        try {
            return LocalDateTime.parse(texto, FORMATO_FECHA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("la fecha '" + texto + "' no tiene el formato mes/día/año hora:minutos");
        }
    }

    private static BigDecimal leerImporte(String texto) {
        BigDecimal importe;
        try {
            importe = new BigDecimal(texto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("el importe '" + texto + "' no es un número");
        }
        if (importe.setScale(2, RoundingMode.HALF_UP).signum() <= 0) {
            throw new IllegalArgumentException("el importe debe ser positivo");
        }
        return importe;
    }

    private static String obligatorio(String valor, String columna) {
        if (valor.isEmpty()) {
            throw new IllegalArgumentException("la columna " + columna + " está vacía");
        }
        return valor;
    }

    private static String sinBom(String texto) {
        return texto.startsWith("\uFEFF") ? texto.substring(1) : texto;
    }
}
