package tds.gastos.vista;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import tds.gastos.Configuracion;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.Formato;
import tds.gastos.negocio.modelo.Persona;
import tds.gastos.negocio.modelo.PoliticaReparto;
import tds.gastos.negocio.modelo.RepartoEquitativo;
import tds.gastos.negocio.modelo.RepartoPorPorcentajes;

/** Diálogo para crear una cuenta compartida, a partes iguales o por porcentajes (HU-19 y HU-20). */
public class NuevaCuentaController {

    private static final int PERSONAS_AL_ABRIR = 2;

    /** Una persona de la lista: su nombre y su porcentaje. */
    private record Fila(TextField nombre, TextField porcentaje) {

        boolean estaVacia() {
            return nombre.getText().isBlank() && porcentaje.getText().isBlank();
        }
    }

    @FXML
    private TextField nombre;
    @FXML
    private RadioButton porPorcentajes;
    @FXML
    private VBox personas;
    @FXML
    private Label error;

    private final List<Fila> filas = new ArrayList<>();
    private ControladorCuentas controlador;
    private CuentaCompartida cuentaCreada;

    @FXML
    private void initialize() {
        controlador = Configuracion.getInstancia().getControladorCuentas();
        for (int i = 0; i < PERSONAS_AL_ABRIR; i++) {
            anadirPersona();
        }
    }

    @FXML
    private void anadirPersona() {
        TextField campoNombre = new TextField();
        campoNombre.setPromptText("Nombre");
        HBox.setHgrow(campoNombre, Priority.ALWAYS);

        TextField campoPorcentaje = new TextField();
        campoPorcentaje.setPromptText("%");
        campoPorcentaje.setPrefWidth(70);
        // El porcentaje solo se pide si el reparto es por porcentajes
        campoPorcentaje.visibleProperty().bind(porPorcentajes.selectedProperty());
        campoPorcentaje.managedProperty().bind(porPorcentajes.selectedProperty());

        Fila fila = new Fila(campoNombre, campoPorcentaje);
        Button quitar = new Button("Quitar");
        HBox linea = new HBox(8, campoNombre, campoPorcentaje, quitar);
        linea.setAlignment(Pos.CENTER_LEFT);
        quitar.setOnAction(e -> {
            filas.remove(fila);
            personas.getChildren().remove(linea);
        });

        filas.add(fila);
        personas.getChildren().add(linea);
    }

    /** Crea la cuenta con lo que hay escrito. Si algo está mal, muestra el error y devuelve false. */
    boolean crear() {
        error.setText("");
        try {
            // Las líneas que se han dejado en blanco no cuentan
            List<Fila> rellenas = filas.stream().filter(f -> !f.estaVacia()).toList();
            List<Persona> lista = rellenas.stream().map(f -> new Persona(f.nombre().getText())).toList();
            cuentaCreada = controlador.crearCuenta(nombre.getText(), lista, leerReparto(rellenas));
            return true;
        } catch (DatoInvalidoException e) {
            error.setText(e.getMessage());
            return false;
        }
    }

    Optional<CuentaCompartida> getCuentaCreada() {
        return Optional.ofNullable(cuentaCreada);
    }

    private PoliticaReparto leerReparto(List<Fila> rellenas) {
        if (!porPorcentajes.isSelected()) {
            return new RepartoEquitativo();
        }
        Map<Persona, BigDecimal> porcentajes = new LinkedHashMap<>();
        // Si un nombre está repetido se suman, y es la cuenta la que avisa de la persona repetida
        rellenas.forEach(f -> porcentajes.merge(new Persona(f.nombre().getText()),
                Formato.leerPorcentaje(f.porcentaje().getText()), BigDecimal::add));
        return new RepartoPorPorcentajes(porcentajes);
    }

    // Para la prueba de las ventanas: cada línea es un nombre y, si hay porcentajes, el suyo
    void escribir(String nombreCuenta, boolean conPorcentajes, List<String[]> lineas) {
        nombre.setText(nombreCuenta);
        porPorcentajes.setSelected(conPorcentajes);
        while (filas.size() < lineas.size()) {
            anadirPersona();
        }
        for (int i = 0; i < lineas.size(); i++) {
            filas.get(i).nombre().setText(lineas.get(i)[0]);
            filas.get(i).porcentaje().setText(conPorcentajes ? lineas.get(i)[1] : "");
        }
    }

    String getError() {
        return error.getText();
    }
}
