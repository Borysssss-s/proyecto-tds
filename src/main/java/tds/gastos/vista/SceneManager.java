package tds.gastos.vista;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Optional;

import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.stage.Stage;
import tds.gastos.App;
import tds.gastos.negocio.modelo.CuentaCompartida;

/**
 * Se encarga de coordinar la navegación entre ventanas.
 */
public class SceneManager {

    private Stage stage;
    private Scene escenaActual;

    public void inicializar(Stage stage) {
        this.stage = stage;
        stage.setTitle("Gestión de Gastos");
        stage.setMinWidth(980);
        stage.setMinHeight(640);
    }

    public void showVentanaPrincipal() {
        cargarYMostrar("VentanaPrincipal");
    }

    /** Muestra el diálogo de nueva cuenta. Devuelve la cuenta creada, o vacío si el usuario cancela. */
    public Optional<CuentaCompartida> showNuevaCuenta() {
        FXMLLoader cargador = crearCargador("NuevaCuenta");
        DialogPane panel = cargar(cargador);
        NuevaCuentaController controlador = cargador.getController();

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setDialogPane(panel);
        Dialogos.preparar(dialogo, "Nueva cuenta compartida");
        dialogo.initOwner(stage);

        Button crear = (Button) panel.lookupButton(ButtonType.OK);
        crear.setText("Crear cuenta");
        // Si hay un error, el diálogo sigue abierto para que el usuario lo corrija
        crear.addEventFilter(ActionEvent.ACTION, evento -> {
            if (!controlador.crear()) {
                evento.consume();
            }
        });
        dialogo.showAndWait();
        return controlador.getCuentaCreada();
    }

    private void cargarYMostrar(String fxml) {
        Parent root = cargar(crearCargador(fxml));
        if (escenaActual == null) {
            escenaActual = new Scene(root);
            stage.setScene(escenaActual);
            stage.show();
        } else {
            escenaActual.setRoot(root);
        }
    }

    private static FXMLLoader crearCargador(String fxml) {
        return new FXMLLoader(App.class.getResource(fxml + ".fxml"));
    }

    private static <T> T cargar(FXMLLoader cargador) {
        try {
            return cargador.load();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

}
