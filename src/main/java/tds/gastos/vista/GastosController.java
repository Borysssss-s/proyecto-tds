package tds.gastos.vista;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import tds.gastos.Configuracion;
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Formato;
import tds.gastos.negocio.modelo.Gasto;

/** Pestaña para registrar, modificar y borrar los gastos personales (HU-01 a HU-05). */
public class GastosController implements Pestana {

    @FXML
    private FormularioGastoController formularioController;
    @FXML
    private TableView<Gasto> tabla;
    @FXML
    private TableColumn<Gasto, LocalDate> colFecha;
    @FXML
    private TableColumn<Gasto, String> colDescripcion;
    @FXML
    private TableColumn<Gasto, Categoria> colCategoria;
    @FXML
    private TableColumn<Gasto, BigDecimal> colImporte;
    @FXML
    private Label total;
    @FXML
    private Button modificar;
    @FXML
    private Button borrar;

    private ControladorGastos controlador;
    private ControladorAlertas controladorAlertas;
    private Runnable alCambiarAvisos = () -> { };

    /** El gasto que se está modificando, o null si el formulario es para uno nuevo. */
    private Gasto enEdicion;

    @FXML
    private void initialize() {
        controlador = Configuracion.getInstancia().getControladorGastos();
        controladorAlertas = Configuracion.getInstancia().getControladorAlertas();

        Campos.columna(colFecha, Gasto::getFecha, Formato::fecha);
        Campos.columna(colDescripcion, Gasto::getDescripcion, Function.identity());
        Campos.columna(colCategoria, Gasto::getCategoria, Categoria::getNombre);
        colCategoria.setComparator((a, b) -> a.getClave().compareTo(b.getClave()));
        Campos.columna(colImporte, Gasto::getImporte, Formato::euros);
        tabla.setPlaceholder(new Label("Todavía no hay gastos. Registra el primero con el formulario."));

        var sinElegir = Bindings.isNull(tabla.getSelectionModel().selectedItemProperty());
        modificar.disableProperty().bind(sinElegir);
        borrar.disableProperty().bind(sinElegir);
        tabla.setOnMouseClicked(clic -> {
            if (clic.getClickCount() == 2) {
                modificar();
            }
        });

        formularioController.iniciar(this::guardar, this::terminarEdicion);
        refrescar();
    }

    @Override
    public void refrescar() {
        List<Gasto> gastos = controlador.getGastos();
        tabla.getItems().setAll(gastos);
        total.setText("Total: " + Formato.euros(controlador.getTotal(gastos)));
        formularioController.refrescarCategorias();
    }

    /** Lo que hay que hacer cuando cambia el número de avisos sin leer. */
    void setAlCambiarAvisos(Runnable accion) {
        alCambiarAvisos = accion;
    }

    private void guardar(FormularioGastoController.Datos datos) {
        long ultimoAviso = controladorAlertas.getUltimaNotificacion();
        if (enEdicion == null) {
            controlador.registrarGasto(datos.importe(), datos.fecha(), datos.categoria(), datos.descripcion());
        } else {
            controlador.modificarGasto(enEdicion.getId(), datos.importe(), datos.fecha(), datos.categoria(),
                    datos.descripcion());
        }
        terminarEdicion();
        refrescar();
        alCambiarAvisos.run();
        Dialogos.avisar(controladorAlertas.getNotificacionesPosteriores(ultimoAviso));
    }

    private void terminarEdicion() {
        enEdicion = null;
        formularioController.limpiar();
    }

    @FXML
    private void modificar() {
        Gasto elegido = tabla.getSelectionModel().getSelectedItem();
        if (elegido != null) {
            enEdicion = elegido;
            formularioController.editar(new FormularioGastoController.Datos(elegido.getImporte(), elegido.getFecha(),
                    elegido.getCategoria(), elegido.getDescripcion(), null));
        }
    }

    @FXML
    private void borrar() {
        Gasto elegido = tabla.getSelectionModel().getSelectedItem();
        String descripcion = elegido.getDescripcion().isBlank()
                ? elegido.getCategoria().getNombre() : elegido.getDescripcion();
        if (Dialogos.confirmarBorrado(Formato.fecha(elegido.getFecha()) + "   " + descripcion + "   "
                + Formato.euros(elegido.getImporte()))) {
            borrar(elegido);
        }
    }

    /** HU-03, después de confirmar. */
    void borrar(Gasto gasto) {
        controlador.borrarGasto(gasto.getId());
        if (gasto.equals(enEdicion)) {
            terminarEdicion();
        }
        refrescar();
    }

    // Para la prueba de las ventanas
    FormularioGastoController getFormulario() {
        return formularioController;
    }

    List<Gasto> getFilas() {
        return List.copyOf(tabla.getItems());
    }

    void elegirYModificar(int fila) {
        tabla.getSelectionModel().select(fila);
        modificar();
    }
}
