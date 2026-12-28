package tds.gastos.vista;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.Region;
import tds.gastos.App;
import tds.gastos.negocio.modelo.Notificacion;

/** Los mensajes que se muestran en una ventana aparte. */
public final class Dialogos {

    private static final String TITULO = "Gestión de Gastos";

    private Dialogos() {
    }

    public static void error(String cabecera, String detalle) {
        crear(AlertType.ERROR, cabecera, detalle).show();
    }

    static void informar(String cabecera, String detalle) {
        crear(AlertType.INFORMATION, cabecera, detalle).show();
    }

    /** Avisa de los límites que se acaban de superar (HU-16). Si no hay ninguno, no muestra nada. */
    static void avisar(List<Notificacion> avisos) {
        if (!avisos.isEmpty()) {
            crear(AlertType.WARNING, avisos.size() == 1 ? "Has superado un límite" : "Has superado varios límites",
                    avisos.stream().map(Notificacion::getMensaje).collect(Collectors.joining("\n\n"))).show();
        }
    }

    /** Pregunta antes de borrar. Devuelve true solo si el usuario lo confirma. */
    static boolean confirmarBorrado(String que) {
        Alert pregunta = crear(AlertType.CONFIRMATION, "¿Borrar este gasto?", que + "\n\nNo se puede deshacer.");
        return pregunta.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    static Optional<String> pedirTexto(String cabecera, String etiqueta) {
        TextInputDialog dialogo = new TextInputDialog();
        preparar(dialogo, cabecera);
        dialogo.setGraphic(null);
        dialogo.setContentText(etiqueta);
        return dialogo.showAndWait();
    }

    /** Título y estilo comunes a todos los diálogos. */
    static void preparar(Dialog<?> dialogo, String cabecera) {
        dialogo.setTitle(TITULO);
        dialogo.setHeaderText(cabecera);
        dialogo.getDialogPane().getStylesheets().add(App.class.getResource("estilo.css").toExternalForm());
    }

    private static Alert crear(AlertType tipo, String cabecera, String detalle) {
        Alert alerta = new Alert(tipo);
        preparar(alerta, cabecera);
        if (detalle.lines().count() > 8) {
            // Un detalle largo, como las líneas mal formadas de un fichero, va en un cuadro con desplazamiento
            TextArea texto = new TextArea(detalle);
            texto.setEditable(false);
            texto.setWrapText(true);
            alerta.getDialogPane().setContent(texto);
        } else {
            alerta.setContentText(detalle);
            alerta.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        }
        return alerta;
    }
}
