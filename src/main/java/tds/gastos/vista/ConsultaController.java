package tds.gastos.vista;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import tds.gastos.Configuracion;
import tds.gastos.dominio.Categoria;
import tds.gastos.dominio.FiltroGastos;
import tds.gastos.dominio.Gasto;
import tds.gastos.negocio.controladores.ControladorGastos;

/**
 * Pestaña de consulta: filtros, tabla y gráficas (HU-07 a HU-14).
 *
 * La vista no calcula nada: arma el filtro con {@link FiltroGastos} y le pide los datos al
 * controlador. El mismo filtro se aplica a la tabla y a las dos gráficas.
 */
public class ConsultaController {

    private static final Locale ES = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Comparator<Map.Entry<Categoria, BigDecimal>> POR_NOMBRE =
            Comparator.comparing(e -> e.getKey().getNombre().toLowerCase(ES));

    @FXML
    private ListView<Month> listaMeses;
    @FXML
    private ListView<Categoria> listaCategorias;
    @FXML
    private DatePicker desde;
    @FXML
    private DatePicker hasta;
    @FXML
    private Label error;
    @FXML
    private TableView<Gasto> tabla;
    @FXML
    private TableColumn<Gasto, String> colFecha;
    @FXML
    private TableColumn<Gasto, String> colDescripcion;
    @FXML
    private TableColumn<Gasto, String> colCategoria;
    @FXML
    private TableColumn<Gasto, String> colImporte;
    @FXML
    private Label total;
    @FXML
    private BarChart<String, Number> graficaBarras;
    @FXML
    private PieChart graficaCircular;

    private ControladorGastos controlador;
    private Predicate<Gasto> filtroActual = FiltroGastos.todos();

    @FXML
    private void initialize() {
        controlador = Configuracion.getInstancia().getControladorGastos();

        listaMeses.getItems().setAll(Month.values());
        listaMeses.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        listaMeses.setCellFactory(l -> celda(m -> m.getDisplayName(TextStyle.FULL_STANDALONE, ES)));
        listaCategorias.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        listaCategorias.setCellFactory(l -> celda(Categoria::getNombre));

        colFecha.setCellValueFactory(c -> texto(c.getValue().getFecha().format(FECHA)));
        colDescripcion.setCellValueFactory(c -> texto(c.getValue().getDescripcion()));
        colCategoria.setCellValueFactory(c -> texto(c.getValue().getCategoria().getNombre()));
        colImporte.setCellValueFactory(c -> texto(c.getValue().getImporte() + " €"));
        tabla.setPlaceholder(new Label("Todavía no hay gastos."));

        refrescar();
    }

    /** Vuelve a leer los datos con el filtro aplicado. Lo llama la ventana principal al entrar en la pestaña. */
    public void refrescar() {
        List<Categoria> elegidas = List.copyOf(seleccion(listaCategorias));
        listaCategorias.getItems().setAll(controlador.getCategorias());
        elegidas.forEach(c -> listaCategorias.getSelectionModel().select(c));
        mostrar();
    }

    @FXML
    private void aplicarFiltros() {
        error.setText("");
        List<Predicate<Gasto>> filtros = new ArrayList<>();

        Set<Month> meses = seleccion(listaMeses);
        if (!meses.isEmpty()) {
            filtros.add(FiltroGastos.porMeses(meses));
        }
        Set<Categoria> categorias = seleccion(listaCategorias);
        if (!categorias.isEmpty()) {
            filtros.add(FiltroGastos.porCategorias(categorias));
        }
        if (desde.getValue() != null || hasta.getValue() != null) {
            // Si falta un extremo, el intervalo queda abierto por ese lado
            LocalDate inicio = desde.getValue() == null ? LocalDate.MIN : desde.getValue();
            LocalDate fin = hasta.getValue() == null ? LocalDate.MAX : hasta.getValue();
            try {
                filtros.add(FiltroGastos.porIntervalo(inicio, fin));
            } catch (IllegalArgumentException e) {
                error.setText(e.getMessage()); // HU-12: se avisa y no se filtra
                return;
            }
        }

        filtroActual = FiltroGastos.combinar(filtros); // HU-14: todos a la vez
        mostrar();
    }

    @FXML
    private void limpiarFiltros() {
        listaMeses.getSelectionModel().clearSelection();
        listaCategorias.getSelectionModel().clearSelection();
        desde.setValue(null);
        hasta.setValue(null);
        error.setText("");
        filtroActual = FiltroGastos.todos();
        mostrar();
    }

    private void mostrar() {
        List<Gasto> gastos = controlador.getGastos(filtroActual);
        BigDecimal suma = controlador.getTotal(filtroActual);
        tabla.getItems().setAll(gastos);
        total.setText("Total: " + suma + " €   (" + gastos.size() + (gastos.size() == 1 ? " gasto)" : " gastos)"));

        List<Map.Entry<Categoria, BigDecimal>> porCategoria = controlador.getTotalPorCategoria(filtroActual)
                .entrySet().stream().sorted(POR_NOMBRE).toList();

        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        porCategoria.forEach(e -> serie.getData().add(new XYChart.Data<>(e.getKey().getNombre(), e.getValue())));
        graficaBarras.getData().clear();
        graficaBarras.getData().add(serie);

        graficaCircular.getData().setAll(porCategoria.stream()
                .map(e -> new PieChart.Data(e.getKey().getNombre() + " (" + porcentaje(e.getValue(), suma) + " %)",
                        e.getValue().doubleValue()))
                .toList());
    }

    private static BigDecimal porcentaje(BigDecimal parte, BigDecimal todo) {
        return parte.multiply(BigDecimal.valueOf(100)).divide(todo, 1, RoundingMode.HALF_EVEN);
    }

    private static <T> Set<T> seleccion(ListView<T> lista) {
        return lista.getSelectionModel().getSelectedItems().stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private static ReadOnlyStringWrapper texto(String valor) {
        return new ReadOnlyStringWrapper(valor);
    }

    private static <T> ListCell<T> celda(Function<T, String> comoTexto) {
        return new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean vacia) {
                super.updateItem(item, vacia);
                setText(vacia || item == null ? null : comoTexto.apply(item));
            }
        };
    }

    // Para la prueba de las ventanas
    List<Gasto> getFilasTabla() {
        return List.copyOf(tabla.getItems());
    }

    int getSectoresGraficaCircular() {
        return graficaCircular.getData().size();
    }
}
