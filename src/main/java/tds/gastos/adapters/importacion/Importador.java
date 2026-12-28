package tds.gastos.adapters.importacion;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Lo que la aplicación necesita de cualquier formato de fichero (el "objetivo" del patrón
 * Adaptador). Cada formato tiene su adaptador, que traduce sus líneas a {@link GastoImportado}.
 *
 * El controlador solo usa esta interfaz: un formato nuevo no le afecta (RNF-4).
 */
public interface Importador {

    /** ¿Este importador entiende un fichero con esta primera línea? */
    boolean reconoce(String primeraLinea);

    /**
     * Lee el fichero entero. Si alguna línea está mal, no devuelve nada: o se importa
     * todo o nada, para no dejar la importación a medias (HU-23).
     *
     * @throws ErrorImportacion si alguna línea no se puede leer; dice cuáles y por qué
     * @throws IOException      si el fichero no se puede abrir
     */
    List<GastoImportado> importar(Path fichero) throws IOException, ErrorImportacion;
}
