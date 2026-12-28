package tds.gastos;

import java.nio.file.Path;

/** Configuración para las pruebas de las ventanas: la real, pero con la base de datos que diga la prueba. */
public final class ConfiguracionPrueba {

    private ConfiguracionPrueba() {
    }

    public static Configuracion instalar(Path fichero) {
        Configuracion configuracion = new ConfiguracionSQLiteImpl(fichero);
        Configuracion.setInstancia(configuracion);
        return configuracion;
    }
}
