package tds.gastos.vista;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import tds.gastos.Configuracion;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.Formato;
import tds.gastos.negocio.modelo.Persona;

/**
 * Formulario con los datos de un gasto (HU-01, HU-02 y HU-21). Lo usan la pestaña de gastos y la de
 * cuentas compartidas, que además pide el pagador.
 *
 * No sabe qué se hace con los datos: se los pasa a la pestaña que lo contiene. Si los rechaza con
 * una {@link DatoInvalidoException}, señala el campo que está mal.
 */
public class FormularioGastoController {

    private static final String CAMPO_ERRONEO = "campo-erroneo";

    /** Lo que ha escrito el usuario. El pagador es null en los gastos personales. */
    record Datos(BigDecimal importe, LocalDate fecha, Categoria categoria, String descripcion, Persona pagador) {
    }

    @FXML
    private Label titulo;
    @FXML
    private TextField importe;
    @FXML
    private DatePicker fecha;
    @FXML
    private ComboBox<Categoria> categoria;
    @FXML
    private TextField descripcion;
    @FXML
    private Label etiquetaPagador;
    @FXML
    private ComboBox<Persona> pagador;
    @FXML
    private Label error;
    @FXML
    private Button cancelar;

    private ControladorGastos controlador;
    private Map<String, Control> campos;
    private Consumer<Datos> alGuardar;
    private Runnable alCancelar;

    @FXML
    private void initialize() {
        controlador = Configuracion.getInstancia().getControladorGastos();
        campos = Map.of("importe", importe, "fecha", fecha, "categoría", categoria, "pagador", pagador);
        Campos.fecha(fecha);
        Campos.desplegable(categoria);
        Campos.desplegable(pagador);
        mostrarPagador(false);
        refrescarCategorias();
        limpiar();
    }

    /** Lo llama la pestaña que contiene el formulario, una sola vez. */
    void iniciar(Consumer<Datos> alGuardar, Runnable alCancelar) {
        this.alGuardar = alGuardar;
        this.alCancelar = alCancelar;
    }

    /** Las personas que pueden pagar. A partir de aquí el formulario pide el pagador. */
    void setPagadores(List<Persona> personas) {
        mostrarPagador(true);
        pagador.getItems().setAll(personas);
        pagador.setValue(null);
    }

    /** Deja el formulario listo para un gasto nuevo, con la fecha de hoy. */
    void limpiar() {
        rellenar("Nuevo gasto", new Datos(null, LocalDate.now(), null, "", null));
        cancelar.setVisible(false);
    }

    /** Carga los datos de un gasto para modificarlo. */
    void editar(Datos datos) {
        rellenar("Modificar gasto", datos);
        cancelar.setVisible(true);
        importe.requestFocus();
    }

    void refrescarCategorias() {
        Categoria elegida = categoria.getValue();
        categoria.getItems().setAll(controlador.getCategorias());
        categoria.setValue(elegida);
    }

    @FXML
    private void guardar() {
        quitarError();
        try {
            alGuardar.accept(new Datos(Formato.leerImporte(importe.getText()), Campos.leerFecha(fecha),
                    categoria.getValue(), descripcion.getText(), pagador.getValue()));
        } catch (DatoInvalidoException e) {
            mostrarError(e);
        }
    }

    @FXML
    private void cancelar() {
        alCancelar.run();
    }

    @FXML
    private void nuevaCategoria() {
        Dialogos.pedirTexto("Nueva categoría", "Nombre:").ifPresent(this::crearCategoria);
    }

    /** HU-04: crea la categoría y la deja elegida. */
    void crearCategoria(String nombre) {
        quitarError();
        try {
            Categoria nueva = controlador.crearCategoria(nombre);
            refrescarCategorias();
            categoria.setValue(nueva);
        } catch (DatoInvalidoException e) {
            mostrarError(e);
        }
    }

    private void rellenar(String cabecera, Datos datos) {
        quitarError();
        titulo.setText(cabecera);
        importe.setText(datos.importe() == null ? "" : datos.importe().toPlainString().replace('.', ','));
        fecha.setValue(datos.fecha());
        fecha.getEditor().setText(Formato.fecha(datos.fecha()));
        categoria.setValue(datos.categoria());
        descripcion.setText(datos.descripcion());
        pagador.setValue(datos.pagador());
    }

    private void mostrarError(DatoInvalidoException e) {
        error.setText(e.getMessage());
        Control campo = campos.get(e.getCampo());
        if (campo != null) {
            campo.getStyleClass().add(CAMPO_ERRONEO);
            campo.requestFocus();
        }
    }

    private void quitarError() {
        error.setText("");
        campos.values().forEach(campo -> campo.getStyleClass().removeAll(CAMPO_ERRONEO));
    }

    private void mostrarPagador(boolean visible) {
        List.of(etiquetaPagador, pagador).forEach(nodo -> {
            nodo.setVisible(visible);
            nodo.setManaged(visible);
        });
    }

    // Para la prueba de las ventanas: escribe en los campos y pulsa Guardar
    void escribirYGuardar(String textoImporte, String textoFecha, Categoria elegida, String texto, Persona quien) {
        importe.setText(textoImporte);
        fecha.getEditor().setText(textoFecha);
        categoria.setValue(elegida);
        descripcion.setText(texto);
        pagador.setValue(quien);
        guardar();
    }

    String getError() {
        return error.getText();
    }

    String getTitulo() {
        return titulo.getText();
    }
}
