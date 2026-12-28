package tds.gastos.adapters.importacion;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;

/**
 * Crea el importador adecuado para un fichero (patrón Método Factoría).
 *
 * Quien importa pide un {@link Importador} sin saber qué clase concreta recibe: la factoría
 * lee la primera línea y elige el adaptador que la reconoce. Para un formato nuevo basta con
 * escribir su adaptador y añadirlo a {@link #FORMATOS}; el controlador no cambia (RNF-4).
 */
public final class FactoriaImportadores {

    /** Los formatos soportados. Un formato nuevo es una línea más aquí. */
    private static final List<Supplier<Importador>> FORMATOS = List.of(
            ImportadorCSVBanco::new
    );

    private FactoriaImportadores() {
    }

    /**
     * Método factoría: devuelve el importador que entiende el fichero.
     *
     * @throws ErrorImportacion si ningún formato lo reconoce o el fichero está vacío
     * @throws IOException      si el fichero no se puede abrir
     */
    public static Importador getImportador(Path fichero) throws IOException, ErrorImportacion {
        String primeraLinea;
        try (BufferedReader lector = Files.newBufferedReader(fichero, StandardCharsets.UTF_8)) {
            primeraLinea = lector.readLine();
        }
        if (primeraLinea == null) {
            throw new ErrorImportacion("El fichero está vacío");
        }
        return FORMATOS.stream()
                .map(Supplier::get)
                .filter(importador -> importador.reconoce(primeraLinea))
                .findFirst()
                .orElseThrow(() -> new ErrorImportacion("Formato de fichero no soportado"));
    }
}
