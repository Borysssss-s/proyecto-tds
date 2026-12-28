package tds.gastos.vista;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

/**
 * Controlador de vista de la ventana principal: contiene las pestañas y, al entrar en una,
 * le pide que vuelva a leer los datos (puede haber gastos o avisos nuevos).
 */
public class VentanaPrincipalController {

    @FXML
    private TabPane pestanas;
    @FXML
    private Tab tabConsulta;
    @FXML
    private Tab tabAlertas;

    // JavaFX inyecta el controlador de cada fx:include con el nombre fx:id + "Controller"
    @FXML
    private ConsultaController consultaController;
    @FXML
    private AlertasController alertasController;

    @FXML
    private void initialize() {
        pestanas.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> {
            if (ahora == tabConsulta) {
                consultaController.refrescar();
            } else if (ahora == tabAlertas) {
                alertasController.refrescar();
            }
        });
    }

    @FXML
    private void salir() {
        Platform.exit();
    }

}
