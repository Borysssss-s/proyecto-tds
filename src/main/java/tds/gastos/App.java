package tds.gastos;

import java.util.Locale;

import com.google.common.base.Throwables;

import javafx.application.Application;
import javafx.stage.Stage;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.modelo.Formato;
import tds.gastos.vista.Dialogos;

/**
 * Punto de entrada de la aplicación (interfaz gráfica JavaFX).
 */
public class App extends Application {

    /** Los botones de los diálogos y el calendario salen en español aunque el sistema esté en otro idioma. */
    @Override
    public void init() {
        Locale.setDefault(Formato.ES);
    }

    @Override
    public void start(Stage stage) {
        // Si la base de datos falla, el usuario ve el error en vez de que no pase nada
        Thread.currentThread().setUncaughtExceptionHandler((hilo, e) -> mostrarFallo(e));

        // Inicialización
        Configuracion configuracion = new ConfiguracionSQLiteImpl();
        Configuracion.setInstancia(configuracion);
        configuracion.getSceneManager().inicializar(stage);

        // Inicio de la aplicación
        configuracion.getSceneManager().showVentanaPrincipal();
    }

    private static void mostrarFallo(Throwable fallo) {
        fallo.printStackTrace();
        // JavaFX envuelve la excepción original: se busca la primera causa
        Throwable causa = Throwables.getRootCause(fallo);
        String detalle = Throwables.getCausalChain(fallo).stream()
                .filter(ErrorPersistenciaException.class::isInstance)
                .map(Throwable::getMessage)
                .findFirst()
                .orElseGet(causa::toString);
        Dialogos.error("Ha fallado la operación", detalle);
    }

    public static void main(String[] args) {
        launch();
    }

}
