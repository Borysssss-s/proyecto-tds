package tds.gastos.consola;

import static com.google.common.base.Preconditions.checkNotNull;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.Formato;
import tds.gastos.negocio.modelo.Gasto;

/**
 * Línea de comandos para registrar, modificar y borrar gastos (HU-06).
 *
 * Es otra vista, como la ventana: lee lo que escribe el usuario, llama a los mismos controladores y
 * muestra el resultado. No contiene reglas de negocio.
 */
public class Consola {

    private static final String SALIR = "salir";

    /** Una palabra, o varias entre comillas: "Ocio nocturno". */
    private static final Pattern PALABRA = Pattern.compile("\"([^\"]*)\"|(\\S+)");

    /** Lo que hace un comando con sus argumentos. */
    @FunctionalInterface
    private interface Accion {
        void ejecutar(List<String> argumentos);
    }

    /** Un comando: cómo se usa, cuántos argumentos necesita como mínimo y qué hace. */
    private record Comando(String uso, String explicacion, int minimo, Accion accion) {
    }

    private final ControladorGastos controladorGastos;
    private final ControladorAlertas controladorAlertas;
    private final PrintStream salida;
    private final Map<String, Comando> comandos = new LinkedHashMap<>();

    public Consola(ControladorGastos controladorGastos, ControladorAlertas controladorAlertas, PrintStream salida) {
        this.controladorGastos = checkNotNull(controladorGastos);
        this.controladorAlertas = checkNotNull(controladorAlertas);
        this.salida = checkNotNull(salida);

        comandos.put("registrar", new Comando("registrar <importe> <fecha> <categoría> [descripción]",
                "Guarda un gasto nuevo", 3, this::registrar));
        comandos.put("modificar", new Comando("modificar <id> <importe> <fecha> <categoría> [descripción]",
                "Cambia un gasto; sin descripción, conserva la que tenía", 4, this::modificar));
        comandos.put("borrar", new Comando("borrar <id>", "Borra un gasto", 1, this::borrar));
        comandos.put("listar", new Comando("listar", "Muestra los gastos con su id", 0, a -> listar()));
        comandos.put("categorias", new Comando("categorias", "Muestra las categorías", 0, a -> listarCategorias()));
        comandos.put("ayuda", new Comando("ayuda", "Muestra esta ayuda", 0, a -> mostrarAyuda()));
    }

    /** Lee y ejecuta comandos hasta que el usuario escribe "salir" o se acaba la entrada. */
    public void atender(Scanner entrada) {
        escribir("Gestión de Gastos. Escribe \"ayuda\" para ver los comandos y \"salir\" para terminar.");
        while (true) {
            salida.print("> ");
            salida.flush();
            if (!entrada.hasNextLine()) {
                return;
            }
            List<String> palabras = separar(entrada.nextLine());
            if (palabras.isEmpty()) {
                continue;
            }
            if (SALIR.equalsIgnoreCase(palabras.get(0))) {
                return;
            }
            ejecutar(palabras);
        }
    }

    /**
     * Ejecuta un comando. Si está mal, muestra el error y la ayuda de uso, y no cambia nada.
     *
     * @param palabras el nombre del comando y sus argumentos; no puede estar vacía
     * @return true si se ha ejecutado bien
     */
    public boolean ejecutar(List<String> palabras) {
        Comando comando = comandos.get(palabras.get(0).toLowerCase(Locale.ROOT));
        if (comando == null) {
            escribir("Error: no existe el comando \"" + palabras.get(0) + "\".");
            mostrarAyuda();
            return false;
        }

        List<String> argumentos = palabras.subList(1, palabras.size());
        if (argumentos.size() < comando.minimo()) {
            escribir("Error: faltan datos.");
            escribir("Uso: " + comando.uso());
            return false;
        }

        try {
            long ultimoAviso = controladorAlertas.getUltimaNotificacion();
            comando.accion().ejecutar(argumentos);
            controladorAlertas.getNotificacionesPosteriores(ultimoAviso)
                    .forEach(aviso -> escribir("AVISO: " + aviso.getMensaje()));
            return true;
        } catch (DatoInvalidoException e) {
            escribir("Error en " + e.getCampo() + ": " + e.getMessage());
            escribir("Uso: " + comando.uso());
        } catch (ErrorPersistenciaException e) {
            escribir("Error: " + e.getMessage());
        }
        return false;
    }

    private void registrar(List<String> argumentos) {
        Gasto gasto = controladorGastos.registrarGasto(Formato.leerImporte(argumentos.get(0)),
                leerFecha(argumentos.get(1)), new Categoria(argumentos.get(2)), unir(argumentos, 3));
        escribir("Gasto registrado: " + describir(gasto));
    }

    private void modificar(List<String> argumentos) {
        long id = leerId(argumentos.get(0));
        BigDecimal importe = Formato.leerImporte(argumentos.get(1));
        LocalDate fecha = leerFecha(argumentos.get(2));
        Categoria categoria = new Categoria(argumentos.get(3));
        String descripcion = argumentos.size() > 4
                ? unir(argumentos, 4)
                : controladorGastos.buscarGasto(id).map(Gasto::getDescripcion).orElse("");

        Gasto gasto = controladorGastos.modificarGasto(id, importe, fecha, categoria, descripcion);
        escribir("Gasto modificado: " + describir(gasto));
    }

    private void borrar(List<String> argumentos) {
        long id = leerId(argumentos.get(0));
        controladorGastos.borrarGasto(id);
        escribir("Gasto " + id + " borrado.");
    }

    private void listar() {
        List<Gasto> gastos = controladorGastos.getGastos();
        if (gastos.isEmpty()) {
            escribir("Todavía no hay gastos.");
            return;
        }
        gastos.forEach(gasto -> escribir(describir(gasto)));
        escribir("Total: " + Formato.euros(controladorGastos.getTotal(gastos)));
    }

    private void listarCategorias() {
        escribir(controladorGastos.getCategorias().stream()
                .map(Categoria::getNombre)
                .collect(Collectors.joining(", ")));
    }

    private void mostrarAyuda() {
        escribir("Comandos:");
        comandos.values().forEach(c -> escribir(String.format("  %-66s %s", c.uso(), c.explicacion())));
        escribir(String.format("  %-66s %s", SALIR, "Termina"));
        escribir("La fecha se escribe como 28/12/2026, o \"hoy\". Si la categoría tiene espacios, va entre comillas.");
    }

    private static String describir(Gasto gasto) {
        String descripcion = gasto.getDescripcion().isEmpty() ? "" : " | " + gasto.getDescripcion();
        return "[" + gasto.getId() + "] " + Formato.fecha(gasto.getFecha()) + " | " + Formato.euros(gasto.getImporte())
                + " | " + gasto.getCategoria() + descripcion;
    }

    private static LocalDate leerFecha(String texto) {
        return "hoy".equalsIgnoreCase(texto) ? LocalDate.now() : Formato.leerFecha(texto);
    }

    private static long leerId(String texto) {
        if (!texto.matches("[1-9]\\d{0,17}")) {
            throw new DatoInvalidoException("id", "\"" + texto + "\" no es un identificador. Míralo con \"listar\"");
        }
        return Long.parseLong(texto);
    }

    /** La descripción puede ir sin comillas: son todas las palabras que quedan. */
    private static String unir(List<String> argumentos, int desde) {
        return argumentos.stream().skip(desde).collect(Collectors.joining(" "));
    }

    private static List<String> separar(String linea) {
        return PALABRA.matcher(linea).results()
                .map(p -> p.group(1) != null ? p.group(1) : p.group(2))
                .toList();
    }

    /** Las consolas de Windows antiguas no tienen el símbolo del euro: en ese caso se escribe EUR. */
    private void escribir(String texto) {
        salida.println(salida.charset().newEncoder().canEncode('€') ? texto : texto.replace("€", "EUR"));
    }
}
