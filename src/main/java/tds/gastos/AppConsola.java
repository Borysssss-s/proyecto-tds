package tds.gastos;

import java.util.List;
import java.util.Scanner;

import tds.gastos.consola.Consola;

/**
 * Punto de entrada de la línea de comandos (HU-06). Usa la misma base de datos que la ventana.
 *
 * Con argumentos ejecuta ese comando y termina; sin ellos, va pidiendo comandos.
 */
public class AppConsola {

    public static void main(String[] args) {
        // El driver de SQLite trae SLF4J, que sin esto llena la pantalla de avisos al arrancar
        System.setProperty("slf4j.internal.verbosity", "ERROR");

        Configuracion configuracion = new ConfiguracionSQLiteImpl();
        Configuracion.setInstancia(configuracion);
        Consola consola = new Consola(configuracion.getControladorGastos(), configuracion.getControladorAlertas(),
                System.out);

        if (args.length > 0) {
            consola.ejecutar(List.of(args));
        } else {
            // La entrada se lee con la misma codificación que la salida, para que las tildes lleguen bien
            consola.atender(new Scanner(System.in, System.out.charset()));
        }
    }
}
