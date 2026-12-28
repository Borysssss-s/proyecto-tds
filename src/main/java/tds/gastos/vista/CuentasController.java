package tds.gastos.vista;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import tds.gastos.Configuracion;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.Formato;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.Persona;

/** Pestaña de cuentas compartidas: cuentas, saldos y gastos de cada una (HU-19 a HU-22). */
public class CuentasController implements Pestana {

    @FXML
    private ListView<CuentaCompartida> listaCuentas;
    @FXML
    private Node detalle;
    @FXML
    private Label nombre;
    @FXML
    private Label reparto;
    @FXML
    private TableView<Map.Entry<Persona, BigDecimal>> tablaSaldos;
    @FXML
    private TableColumn<Map.Entry<Persona, BigDecimal>, String> colPersona;
    @FXML
    private TableColumn<Map.Entry<Persona, BigDecimal>, BigDecimal> colSaldo;
    @FXML
    private TableColumn<Map.Entry<Persona, BigDecimal>, String> colEstado;
    @FXML
    private TableView<GastoCompartido> tablaGastos;
    @FXML
    private TableColumn<GastoCompartido, LocalDate> colFecha;
    @FXML
    private TableColumn<GastoCompartido, String> colDescripcion;
    @FXML
    private TableColumn<GastoCompartido, String> colCategoria;
    @FXML
    private TableColumn<GastoCompartido, String> colPagador;
    @FXML
    private TableColumn<GastoCompartido, BigDecimal> colImporte;
    @FXML
    private Label total;
    @FXML
    private Button modificar;
    @FXML
    private Button borrar;
    @FXML
    private FormularioGastoController formularioController;

    private ControladorCuentas controlador;

    /** El gasto que se está modificando, o null si el formulario es para uno nuevo. */
    private GastoCompartido enEdicion;

    @FXML
    private void initialize() {
        controlador = Configuracion.getInstancia().getControladorCuentas();

        Campos.columna(colPersona, saldo -> saldo.getKey().nombre(), Function.identity());
        Campos.columna(colSaldo, Map.Entry::getValue, Formato::euros);
        Campos.columna(colEstado, saldo -> describirSaldo(saldo.getValue()), Function.identity());

        Campos.columna(colFecha, GastoCompartido::getFecha, Formato::fecha);
        Campos.columna(colDescripcion, GastoCompartido::getDescripcion, Function.identity());
        Campos.columna(colCategoria, g -> g.getCategoria().getNombre(), Function.identity());
        Campos.columna(colPagador, g -> g.getPagador().nombre(), Function.identity());
        Campos.columna(colImporte, GastoCompartido::getImporte, Formato::euros);
        listaCuentas.setPlaceholder(new Label("Todavía no hay cuentas."));
        tablaGastos.setPlaceholder(new Label("Esta cuenta todavía no tiene gastos."));

        BooleanBinding sinElegir = Bindings.isNull(tablaGastos.getSelectionModel().selectedItemProperty());
        modificar.disableProperty().bind(sinElegir);
        borrar.disableProperty().bind(sinElegir);
        tablaGastos.setOnMouseClicked(clic -> {
            if (clic.getClickCount() == 2) {
                modificar();
            }
        });
        // Sin una cuenta elegida no hay nada que enseñar ni dónde registrar un gasto
        detalle.visibleProperty().bind(Bindings.isNotNull(listaCuentas.getSelectionModel().selectedItemProperty()));

        formularioController.iniciar(this::guardar, this::terminarEdicion);
        listaCuentas.getSelectionModel().selectedItemProperty().addListener((obs, antes, cuenta) -> {
            if (cuenta != null) {
                mostrar(cuenta);
            }
        });
        refrescar();
    }

    @Override
    public void refrescar() {
        CuentaCompartida elegida = listaCuentas.getSelectionModel().getSelectedItem();
        refrescar(elegida == null ? CuentaCompartida.SIN_GUARDAR : elegida.getId());
    }

    /** Vuelve a leer las cuentas y deja elegida la de ese id; si no está, la primera. */
    private void refrescar(long idElegida) {
        formularioController.refrescarCategorias();
        listaCuentas.getItems().setAll(controlador.getCuentas());
        listaCuentas.getSelectionModel().selectFirst();
        listaCuentas.getItems().stream()
                .filter(c -> c.getId() == idElegida)
                .findFirst()
                .ifPresent(listaCuentas.getSelectionModel()::select);
    }

    private void mostrar(CuentaCompartida cuenta) {
        nombre.setText(cuenta.getNombre());
        reparto.setText(cuenta.getReparto().describir(cuenta.getPersonas()));
        tablaSaldos.getItems().setAll(cuenta.getSaldos().entrySet());
        tablaGastos.getItems().setAll(cuenta.getGastos());
        total.setText("Total: " + Formato.euros(cuenta.getTotal()));
        formularioController.setPagadores(cuenta.getPersonas());
        terminarEdicion();
    }

    private static String describirSaldo(BigDecimal saldo) {
        return switch (saldo.signum()) {
            case 1 -> "le deben";
            case -1 -> "debe";
            default -> "en paz";
        };
    }

    @FXML
    private void nuevaCuenta() {
        Configuracion.getInstancia().getSceneManager().showNuevaCuenta()
                .ifPresent(cuenta -> refrescar(cuenta.getId()));
    }

    private void guardar(FormularioGastoController.Datos datos) {
        long idCuenta = listaCuentas.getSelectionModel().getSelectedItem().getId();
        if (enEdicion == null) {
            controlador.registrarGasto(idCuenta, datos.importe(), datos.fecha(), datos.categoria(),
                    datos.descripcion(), datos.pagador());
        } else {
            controlador.modificarGasto(idCuenta, enEdicion.getId(), datos.importe(), datos.fecha(),
                    datos.categoria(), datos.descripcion(), datos.pagador());
        }
        refrescar(idCuenta);
    }

    private void terminarEdicion() {
        enEdicion = null;
        formularioController.limpiar();
    }

    @FXML
    private void modificar() {
        GastoCompartido elegido = tablaGastos.getSelectionModel().getSelectedItem();
        if (elegido != null) {
            enEdicion = elegido;
            formularioController.editar(new FormularioGastoController.Datos(elegido.getImporte(), elegido.getFecha(),
                    elegido.getCategoria(), elegido.getDescripcion(), elegido.getPagador()));
        }
    }

    @FXML
    private void borrar() {
        GastoCompartido elegido = tablaGastos.getSelectionModel().getSelectedItem();
        if (Dialogos.confirmarBorrado(Formato.fecha(elegido.getFecha()) + "   " + elegido.getDescripcion() + "   "
                + Formato.euros(elegido.getImporte()) + ", pagado por " + elegido.getPagador())) {
            controlador.borrarGasto(elegido.getId());
            refrescar();
        }
    }

    // Para la prueba de las ventanas
    FormularioGastoController getFormulario() {
        return formularioController;
    }

    Map<Persona, BigDecimal> getSaldosMostrados() {
        return tablaSaldos.getItems().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }
}
