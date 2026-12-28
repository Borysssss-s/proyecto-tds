package tds.gastos.vista;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.FileChooser;
import javafx.stage.FileChooser.ExtensionFilter;
import tds.gastos.Configuracion;
import tds.gastos.adapters.importacion.ErrorImportacion;
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ResultadoImportacion;

/**
 * Controlador de vista de la ventana principal: el menú y las pestañas. Al entrar en una pestaña
 * le pide que vuelva a leer los datos, porque puede haber gastos o avisos nuevos.
 */
public class VentanaPrincipalController {

    @FXML
    private TabPane pestanas;
    @FXML
    private Tab tabGastos;
    @FXML
    private Tab tabConsulta;
    @FXML
    private Tab tabCuentas;
    @FXML
    private Tab tabAlertas;

    // JavaFX inyecta el controlador de cada fx:include con el nombre fx:id + "Controller"
    @FXML
    private GastosController gastosController;
    @FXML
    private ConsultaController consultaController;
    @FXML
    private CuentasController cuentasController;
    @FXML
    private AlertasController alertasController;

    private ControladorAlertas controladorAlertas;
    private Map<Tab, Pestana> contenidos;

    @FXML
    private void initialize() {
        controladorAlertas = Configuracion.getInstancia().getControladorAlertas();
        contenidos = Map.of(tabGastos, gastosController, tabConsulta, consultaController,
                tabCuentas, cuentasController, tabAlertas, alertasController);

        pestanas.getSelectionModel().selectedItemProperty()
                .addListener((obs, antes, ahora) -> contenidos.get(ahora).refrescar());
        gastosController.setAlCambiarAvisos(this::mostrarAvisosSinLeer);
        alertasController.setAlCambiarAvisos(this::mostrarAvisosSinLeer);
        mostrarAvisosSinLeer();
    }

    @FXML
    private void importar() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Importar gastos");
        selector.getExtensionFilters().addAll(new ExtensionFilter("Ficheros de texto", "*.csv", "*.txt"),
                new ExtensionFilter("Todos los ficheros", "*.*"));
        File elegido = selector.showOpenDialog(pestanas.getScene().getWindow());
        if (elegido != null) {
            importar(elegido.toPath());
        }
    }

    /** HU-23: importa el fichero y muestra el resultado o las líneas que están mal. */
    void importar(Path fichero) {
        long ultimoAviso = controladorAlertas.getUltimaNotificacion();
        try {
            ResultadoImportacion resultado =
                    Configuracion.getInstancia().getControladorImportacion().importar(fichero);
            Dialogos.informar("Importación terminada", describir(resultado));
        } catch (ErrorImportacion e) {
            Dialogos.error("No se ha importado ningún gasto", e.getMessage());
            return;
        } catch (IOException e) {
            Dialogos.error("No se ha importado ningún gasto",
                    "No se puede leer el fichero. Comprueba que existe y que es de texto en UTF-8.");
            return;
        }
        contenidos.values().forEach(Pestana::refrescar);
        mostrarAvisosSinLeer();
        Dialogos.avisar(controladorAlertas.getNotificacionesPosteriores(ultimoAviso));
    }

    private static String describir(ResultadoImportacion resultado) {
        String texto = "Gastos personales: " + resultado.getPersonales()
                + "\nGastos en cuentas compartidas: " + resultado.getCompartidos();
        if (resultado.getAvisos().isEmpty()) {
            return texto;
        }
        return texto + "\n\nLíneas que se han saltado: " + resultado.getAvisos().size()
                + "\n" + String.join("\n", resultado.getAvisos());
    }

    private void mostrarAvisosSinLeer() {
        long sinLeer = controladorAlertas.getNumeroNoLeidas();
        tabAlertas.setText("Alertas y notificaciones" + (sinLeer == 0 ? "" : " (" + sinLeer + ")"));
    }

    @FXML
    private void salir() {
        Platform.exit();
    }

    // Para la prueba de las ventanas
    String getTituloAlertas() {
        return tabAlertas.getText();
    }

    GastosController getGastosController() {
        return gastosController;
    }

    void elegirPestana(int posicion) {
        pestanas.getSelectionModel().select(posicion);
    }
}
