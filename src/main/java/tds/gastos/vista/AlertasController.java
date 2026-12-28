package tds.gastos.vista;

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
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.Formato;
import tds.gastos.negocio.modelo.Notificacion;
import tds.gastos.negocio.modelo.PeriodoAlerta;

/** Pestaña de alertas e historial de notificaciones (HU-15 a HU-18). */
public class AlertasController implements Pestana {

    private static final String NO_LEIDA = "no-leida";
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

    private ControladorAlertas controlador;
    private ControladorGastos controladorGastos;
    private Runnable alCambiarAvisos = () -> { };

    @FXML
    private void initialize() {
        controlador = Configuracion.getInstancia().getControladorAlertas();
        controladorGastos = Configuracion.getInstancia().getControladorGastos();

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
                getStyleClass().removeAll(NO_LEIDA);
                if (!vacia && n != null && !n.isLeida()) {
                    getStyleClass().add(NO_LEIDA);
                }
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

    /** Vuelve a leer alertas, categorías y avisos. */
    @Override
    public void refrescar() {
        String categoriaElegida = comboCategoria.getValue();
        comboCategoria.getItems().setAll(Stream.concat(Stream.of(TODAS),
                controladorGastos.getCategorias().stream().map(Categoria::getNombre)).toList());
        comboCategoria.setValue(categoriaElegida == null ? TODAS : categoriaElegida);

        listaAlertas.getItems().setAll(controlador.getAlertas());
        listaNotificaciones.getItems().setAll(controlador.getNotificaciones());
        actualizarNoLeidas();
    }

    /** Lo que hay que hacer cuando cambia el número de avisos sin leer (la ventana principal pone el total). */
    void setAlCambiarAvisos(Runnable accion) {
        alCambiarAvisos = accion;
    }

    @FXML
    private void crearAlerta() {
        error.setText("");
        String nombre = comboCategoria.getValue();
        Categoria categoria = nombre == null || TODAS.equals(nombre) ? null : new Categoria(nombre);
        try {
            controlador.crearAlerta(Formato.leerImporte(campoLimite.getText()), comboPeriodo.getValue(), categoria);
        } catch (DatoInvalidoException e) {
            error.setText(e.getMessage()); // HU-15: el límite no es un número positivo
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
        alCambiarAvisos.run();
        noLeidas.setText(n == 0 ? "No hay notificaciones sin leer." : "Sin leer: " + n);
    }

    // Para la prueba de las ventanas
    List<Alerta> getAlertasMostradas() {
        return List.copyOf(listaAlertas.getItems());
    }
}
