package tds.gastos.negocio.controladores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.adapters.repository.impl.AlertaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.BaseDatosSQLite;
import tds.gastos.adapters.repository.impl.CategoriaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.GastoRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.NotificacionRepositorySQLiteImpl;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.FiltroGastos;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.Notificacion;
import tds.gastos.negocio.modelo.PeriodoMensual;
import tds.gastos.negocio.modelo.PeriodoSemanal;

/** Las historias de B2 de punta a punta: controlador, dominio y SQLite. */
class ControladorB2Test {

    @TempDir
    Path carpeta;

    private final Categoria comida = new Categoria("Alimentación");
    private final Categoria juegos = new Categoria("Videojuegos");

    private ControladorGastos controlador;

    @BeforeEach
    void preparar() {
        BaseDatosSQLite bd = new BaseDatosSQLite(carpeta.resolve("prueba.db"));
        controlador = new ControladorGastos(new GastoRepositorySQLiteImpl(bd), new CategoriaRepositorySQLiteImpl(bd),
                new AlertaRepositorySQLiteImpl(bd), new NotificacionRepositorySQLiteImpl(bd));
        controlador.crearCategoria("Videojuegos");
    }

    /** Registra un gasto y devuelve los avisos nuevos que han quedado en el historial. */
    private List<Notificacion> registrar(String importe, LocalDate fecha, Categoria categoria) {
        int antes = controlador.getNotificaciones().size();
        controlador.registrarGasto(new BigDecimal(importe), fecha, categoria, "");
        List<Notificacion> despues = controlador.getNotificaciones();
        return despues.subList(0, despues.size() - antes);
    }

    @Test
    void laTablaSaleDelMasRecienteAlMasAntiguo() {
        registrar("5", LocalDate.of(2026, 7, 1), comida);
        registrar("7", LocalDate.of(2026, 8, 1), comida);
        registrar("6", LocalDate.of(2026, 7, 15), juegos);

        List<LocalDate> fechas = controlador.getGastos(FiltroGastos.todos()).stream().map(Gasto::getFecha).toList();

        assertEquals(List.of(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 7, 15), LocalDate.of(2026, 7, 1)), fechas);
        assertEquals(new BigDecimal("18.00"), controlador.getTotal(controlador.getGastos()));
    }

    @Test
    void losTotalesDeLasGraficasRespetanElFiltro() {
        registrar("5", LocalDate.of(2026, 7, 1), comida);
        registrar("7", LocalDate.of(2026, 8, 1), comida);
        registrar("6", LocalDate.of(2026, 7, 15), juegos);

        var porCategoria = controlador.getTotalPorCategoria(FiltroGastos.porMeses(Set.of(Month.JULY)));

        assertEquals(new BigDecimal("5.00"), porCategoria.get(comida));
        assertEquals(new BigDecimal("6.00"), porCategoria.get(juegos));
    }

    @Test
    void elCalendarioAgrupaLosGastosDelMesPorDia() {
        registrar("5", LocalDate.of(2026, 7, 1), comida);
        registrar("7", LocalDate.of(2026, 8, 1), comida);
        registrar("6", LocalDate.of(2026, 7, 15), juegos);
        registrar("3", LocalDate.of(2026, 7, 15), comida);

        var julio = controlador.getGastosPorDia(FiltroGastos.todos(), YearMonth.of(2026, 7));

        assertEquals(List.of(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 15)), List.copyOf(julio.keySet()));
        assertEquals(2, julio.get(LocalDate.of(2026, 7, 15)).size());

        var soloJuegos = controlador.getGastosPorDia(FiltroGastos.porCategorias(Set.of(juegos)), YearMonth.of(2026, 7));
        assertEquals(1, soloJuegos.get(LocalDate.of(2026, 7, 15)).size(), "respeta el filtro");
        assertTrue(controlador.getGastosPorDia(FiltroGastos.todos(), YearMonth.of(2026, 9)).isEmpty());
    }

    @Test
    void lasCategoriasDelFiltroIncluyenLasPredefinidasYLasNuevas() {
        registrar("6", LocalDate.of(2026, 7, 15), juegos);

        List<Categoria> categorias = controlador.getCategorias();

        assertTrue(categorias.containsAll(Categoria.getPredefinidas()));
        assertTrue(categorias.contains(juegos));
        assertEquals(categorias.size(), Set.copyOf(categorias).size(), "sin repetidas");
    }

    @Test
    void ejemploDeHU16_mensualDe100Con90YUnGastoDe20() {
        controlador.crearAlerta(new BigDecimal("100"), new PeriodoMensual(), null);
        LocalDate dia = LocalDate.of(2026, 12, 3);

        assertTrue(registrar("90", dia, comida).isEmpty());
        List<Notificacion> avisos = registrar("20", dia.plusDays(1), comida);

        assertEquals(1, avisos.size());
        assertTrue(avisos.get(0).getMensaje().contains("110.00"));
        assertTrue(registrar("5", dia.plusDays(2), comida).isEmpty(), "no se repite en el mismo mes");
        assertEquals(1, controlador.getNotificaciones().size(), "queda en el historial");
        assertEquals(1, controlador.getNumeroNoLeidas());
    }

    @Test
    void cadaAlertaAvisaPorSuCuenta() {
        controlador.crearAlerta(new BigDecimal("50"), new PeriodoSemanal(), null);
        controlador.crearAlerta(new BigDecimal("30"), new PeriodoMensual(), juegos);

        List<Notificacion> avisos = registrar("60", LocalDate.of(2026, 12, 2), juegos);

        assertEquals(2, avisos.size());
    }

    @Test
    void alBorrarLaAlertaDejaDeAvisarPeroElHistorialSigue() {
        Alerta alerta = controlador.crearAlerta(new BigDecimal("10"), new PeriodoSemanal(), null);
        registrar("20", LocalDate.of(2026, 12, 1), comida);

        controlador.borrarAlerta(alerta);

        assertTrue(controlador.getAlertas().isEmpty());
        assertTrue(registrar("20", LocalDate.of(2026, 12, 8), comida).isEmpty(), "otra semana, pero ya no hay alerta");
        assertEquals(1, controlador.getNotificaciones().size());
    }

    @Test
    void abrirUnaNotificacionLaMarcaComoLeida() {
        controlador.crearAlerta(new BigDecimal("10"), new PeriodoSemanal(), null);
        registrar("20", LocalDate.of(2026, 12, 1), comida);
        Notificacion n = controlador.getNotificaciones().get(0);

        controlador.marcarLeida(n);

        assertTrue(controlador.getNotificaciones().get(0).isLeida());
        assertEquals(0, controlador.getNumeroNoLeidas());
    }

    @Test
    void elGastoNuevoNoSeCuentaDosVecesAlLeerloDeLaBaseDeDatos() {
        controlador.crearAlerta(new BigDecimal("100"), new PeriodoMensual(), null);

        // 60 no supera 100. Si se sumara también la copia leída de SQLite, serían 120 y avisaría
        assertTrue(registrar("60", LocalDate.of(2026, 12, 3), comida).isEmpty());
    }

    @Test
    void unaAlertaDeUnaCategoriaQueNoExisteNoSeGuarda() {
        assertThrows(DatoInvalidoException.class,
                () -> controlador.crearAlerta(BigDecimal.TEN, new PeriodoMensual(), new Categoria("Inventada")));
        assertTrue(controlador.getAlertas().isEmpty());
    }

    @Test
    void unLimiteNoPositivoNoSeGuarda() {
        assertThrows(IllegalArgumentException.class,
                () -> controlador.crearAlerta(new BigDecimal("-5"), new PeriodoMensual(), null));
        assertFalse(controlador.getAlertas().iterator().hasNext());
    }
}
