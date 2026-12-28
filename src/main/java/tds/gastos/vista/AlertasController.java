package tds.gastos.vista;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Stream;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import tds.gastos.Configuracion;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Notificacion;
import tds.gastos.negocio.modelo.PeriodoAlerta;
import tds.gastos.negocio.controladores.ControladorGastos;

/** Pestaña de alertas e historial de notificaciones (HU-15 a HU-18). */
public class AlertasController {

    private static final String TODAS = "Todas las categorías";
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML
    private TextField campoLimite;
    @FXML
    private ComboBox<PeriodoAlerta> comboPeriodo;
    @FXML
    private ComboBox<String> comboCategoria;
    @FXML
    private Label error;
    @FXML
    private ListView<Alerta> listaAlertas;
    @FXML
    private ListView<Notificacion> listaNotificaciones;
    @FXML
    private Label noLeidas;

    private ControladorGastos controlador;

    @FXML
    private void initialize() {
        controlador = Configuracion.getInstancia().getControladorGastos();

        // Las estrategias de periodo van directamente en el desplegable
        comboPeriodo.getItems().setAll(PeriodoAlerta.disponibles());
        comboPeriodo.setConverter(new StringConverter<>() {
            @Override
            public String toString(PeriodoAlerta periodo) {
                return periodo == null ? "" : periodo.getNombre();
            }

            @Override
            public PeriodoAlerta fromString(String texto) {
                return PeriodoAlerta.porNombre(texto);
            }
        });
        comboPeriodo.getSelectionModel().selectFirst();

        listaNotificaciones.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(Notificacion n, boolean vacia) {
                super.updateItem(n, vacia);
                setText(vacia || n == null ? null : n.getFecha().format(FECHA_HORA) + "   " + n.getMensaje());
                setStyle(vacia || n == null || n.isLeida() ? "" : "-fx-font-weight: bold;");
            }

            {
                // Los avisos largos pasan a la línea siguiente en vez de cortarse
                setWrapText(true);
                setPrefWidth(0);
            }
        });
        listaNotificaciones.getSelectionModel().selectedItemProperty().addListener((obs, antes, elegida) -> {
            if (elegida != null && !elegida.isLeida()) {
                controlador.marcarLeida(elegida);
                listaNotificaciones.refresh();
                actualizarNoLeidas();
            }
        });

        refrescar();
    }

    /** Vuelve a leer alertas, categorías y avisos. Lo llama la ventana principal al entrar en la pestaña. */
    public void refrescar() {
        String categoriaElegida = comboCategoria.getValue();
        comboCategoria.getItems().setAll(Stream.concat(Stream.of(TODAS),
                controlador.getCategorias().stream().map(Categoria::getNombre)).toList());
        comboCategoria.setValue(categoriaElegida == null ? TODAS : categoriaElegida);

        listaAlertas.getItems().setAll(controlador.getAlertas());
        listaNotificaciones.getItems().setAll(controlador.getNotificaciones());
        actualizarNoLeidas();
    }

    @FXML
    private void crearAlerta() {
        error.setText("");
        BigDecimal limite;
        try {
            limite = new BigDecimal(campoLimite.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            error.setText("Escribe el límite como un número, por ejemplo 100 o 49,90.");
            return;
        }
        String nombre = comboCategoria.getValue();
        Categoria categoria = nombre == null || TODAS.equals(nombre) ? null : new Categoria(nombre);
        try {
            controlador.crearAlerta(limite, comboPeriodo.getValue(), categoria);
        } catch (IllegalArgumentException | NullPointerException e) {
            error.setText(e.getMessage()); // HU-15: límite no positivo o falta el periodo
            return;
        }
        campoLimite.clear();
        refrescar();
    }

    @FXML
    private void borrarAlerta() {
        error.setText("");
        Alerta elegida = listaAlertas.getSelectionModel().getSelectedItem();
        if (elegida == null) {
            error.setText("Elige en la lista la alerta que quieres borrar.");
            return;
        }
        controlador.borrarAlerta(elegida);
        refrescar();
    }

    private void actualizarNoLeidas() {
        long n = controlador.getNumeroNoLeidas();
        noLeidas.setText(n == 0 ? "No hay notificaciones sin leer." : "Sin leer: " + n);
    }

    // Para la prueba de las ventanas
    List<Alerta> getAlertasMostradas() {
        return List.copyOf(listaAlertas.getItems());
    }
}
