package tds.gastos.vista;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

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
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import tds.gastos.Configuracion;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.FiltroGastos;
import tds.gastos.negocio.modelo.Formato;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.controladores.ControladorGastos;

/**
 * Pestaña de consulta: filtros, tabla, gráficas y calendario (HU-07 a HU-14).
 *
 * La vista no calcula nada: arma el filtro con {@link FiltroGastos} y le pide los datos al
 * controlador. El mismo filtro se aplica a la tabla, a las dos gráficas y al calendario.
 */
public class ConsultaController implements Pestana {

    private static final Comparator<Map.Entry<Categoria, BigDecimal>> POR_NOMBRE =
            Comparator.comparing(e -> e.getKey().getNombre().toLowerCase(Formato.ES));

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
    private TableColumn<Gasto, LocalDate> colFecha;
    @FXML
    private TableColumn<Gasto, String> colDescripcion;
    @FXML
    private TableColumn<Gasto, String> colCategoria;
    @FXML
    private TableColumn<Gasto, BigDecimal> colImporte;
    @FXML
    private Label total;
    @FXML
    private BarChart<String, Number> graficaBarras;
    @FXML
    private PieChart graficaCircular;
    @FXML
    private Label tituloMes;
    @FXML
    private GridPane calendario;

    private ControladorGastos controlador;
    private Predicate<Gasto> filtroActual = FiltroGastos.todos();
    /** Mes que enseña el calendario; null para que salte al mes del gasto más reciente. */
    private YearMonth mesCalendario;

    @FXML
    private void initialize() {
        controlador = Configuracion.getInstancia().getControladorGastos();

        listaMeses.getItems().setAll(Month.values());
        listaMeses.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        listaMeses.setCellFactory(l -> celda(m -> m.getDisplayName(TextStyle.FULL_STANDALONE, Formato.ES)));
        listaCategorias.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        listaCategorias.setCellFactory(l -> celda(Categoria::getNombre));

        Campos.fecha(desde);
        Campos.fecha(hasta);
        Campos.columna(colFecha, Gasto::getFecha, Formato::fecha);
        Campos.columna(colDescripcion, Gasto::getDescripcion, Function.identity());
        Campos.columna(colCategoria, g -> g.getCategoria().getNombre(), Function.identity());
        Campos.columna(colImporte, Gasto::getImporte, Formato::euros);
        tabla.setPlaceholder(new Label("No hay gastos que mostrar."));

        for (int i = 0; i < 7; i++) {
            ColumnConstraints columna = new ColumnConstraints();
            columna.setPercentWidth(100.0 / 7);
            calendario.getColumnConstraints().add(columna);
        }

        refrescar();
    }

    /** Vuelve a leer los datos con el filtro que esté aplicado. */
    @Override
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
            } catch (DatoInvalidoException e) {
                error.setText(e.getMessage()); // HU-12: se avisa y no se filtra
                return;
            }
        }

        filtroActual = FiltroGastos.combinar(filtros); // HU-14: todos a la vez
        mesCalendario = null;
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
        mesCalendario = null;
        mostrar();
    }

    @FXML
    private void mesAnterior() {
        mesCalendario = mesCalendario.minusMonths(1);
        pintarCalendario();
    }

    @FXML
    private void mesSiguiente() {
        mesCalendario = mesCalendario.plusMonths(1);
        pintarCalendario();
    }

    private void mostrar() {
        List<Gasto> gastos = controlador.getGastos(filtroActual);
        BigDecimal suma = controlador.getTotal(gastos);
        tabla.getItems().setAll(gastos);
        total.setText("Total: " + Formato.euros(suma) + "   (" + gastos.size() + (gastos.size() == 1 ? " gasto)" : " gastos)"));

        List<Map.Entry<Categoria, BigDecimal>> porCategoria = controlador.getTotalPorCategoria(filtroActual)
                .entrySet().stream().sorted(POR_NOMBRE).toList();

        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        porCategoria.forEach(e -> serie.getData().add(new XYChart.Data<>(e.getKey().getNombre(), e.getValue())));
        graficaBarras.getData().clear();
        graficaBarras.getData().add(serie);

        graficaCircular.getData().setAll(porCategoria.stream()
                .map(e -> new PieChart.Data(e.getKey().getNombre() + " (" + Formato.numero(porcentaje(e.getValue(), suma)) + " %)",
                        e.getValue().doubleValue()))
                .toList());

        if (mesCalendario == null) {
            // Al abrir o al cambiar el filtro, el calendario va al mes del gasto más reciente
            mesCalendario = gastos.isEmpty() ? YearMonth.now() : YearMonth.from(gastos.get(0).getFecha());
        }
        pintarCalendario();
    }

    /** HU-10: una casilla por día del mes, de lunes a domingo, con cada gasto, su descripción e importe. */
    private void pintarCalendario() {
        Map<LocalDate, List<Gasto>> porDia = controlador.getGastosPorDia(filtroActual, mesCalendario);
        BigDecimal totalMes = porDia.values().stream().flatMap(List::stream)
                .map(Gasto::getImporte).reduce(BigDecimal.ZERO, BigDecimal::add);
        String mes = mesCalendario.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, Formato.ES);
        tituloMes.setText(mes.substring(0, 1).toUpperCase(Formato.ES) + mes.substring(1) + " " + mesCalendario.getYear()
                + "   ·   " + Formato.euros(totalMes));

        calendario.getChildren().clear();
        for (DayOfWeek dia : DayOfWeek.values()) {
            Label cabecera = new Label(dia.getDisplayName(TextStyle.FULL_STANDALONE, Formato.ES));
            cabecera.getStyleClass().add("etiqueta");
            calendario.add(cabecera, dia.getValue() - 1, 0);
        }

        int hueco = mesCalendario.atDay(1).getDayOfWeek().getValue() - 1; // días antes del 1 en la primera fila
        for (int d = 1; d <= mesCalendario.lengthOfMonth(); d++) {
            List<Gasto> delDia = porDia.getOrDefault(mesCalendario.atDay(d), List.of());
            VBox casilla = new VBox(2);
            casilla.getStyleClass().add("dia");
            if (!delDia.isEmpty()) {
                casilla.getStyleClass().add("dia-con-gastos");
            }
            Label numero = new Label(String.valueOf(d));
            numero.getStyleClass().add("etiqueta");
            casilla.getChildren().add(numero);
            for (Gasto g : delDia) {
                String descripcion = g.getDescripcion().isBlank() ? g.getCategoria().getNombre() : g.getDescripcion();
                Label linea = new Label(descripcion + "  " + Formato.euros(g.getImporte()));
                linea.getStyleClass().add("gasto-del-dia");
                linea.setWrapText(true);
                linea.setTooltip(new Tooltip(g.getCategoria().getNombre() + ": " + descripcion + ", " + Formato.euros(g.getImporte())));
                casilla.getChildren().add(linea);
            }
            int posicion = hueco + d - 1;
            calendario.add(casilla, posicion % 7, 1 + posicion / 7);
        }
    }

    private static BigDecimal porcentaje(BigDecimal parte, BigDecimal todo) {
        return parte.multiply(BigDecimal.valueOf(100)).divide(todo, 1, RoundingMode.HALF_EVEN);
    }

    private static <T> Set<T> seleccion(ListView<T> lista) {
        return lista.getSelectionModel().getSelectedItems().stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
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

    // Para la prueba de las ventanas: elige los filtros y pulsa Aplicar
    void elegirYAplicar(List<Month> meses, List<Categoria> categorias, LocalDate inicio, LocalDate fin) {
        limpiarFiltros();
        meses.forEach(listaMeses.getSelectionModel()::select);
        categorias.forEach(listaCategorias.getSelectionModel()::select);
        desde.setValue(inicio);
        hasta.setValue(fin);
        aplicarFiltros();
    }

    String getError() {
        return error.getText();
    }

    List<Gasto> getFilasTabla() {
        return List.copyOf(tabla.getItems());
    }

    int getSectoresGraficaCircular() {
        return graficaCircular.getData().size();
    }

    String getTituloCalendario() {
        return tituloMes.getText();
    }
}
