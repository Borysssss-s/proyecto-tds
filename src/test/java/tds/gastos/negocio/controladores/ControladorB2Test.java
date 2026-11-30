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

import tds.gastos.dominio.Alerta;
import tds.gastos.dominio.Categoria;
import tds.gastos.dominio.FiltroGastos;
import tds.gastos.dominio.Gasto;
import tds.gastos.dominio.Notificacion;
import tds.gastos.dominio.PeriodoMensual;
import tds.gastos.dominio.PeriodoSemanal;
import tds.gastos.persistencia.BaseDatos;
import tds.gastos.persistencia.RepositorioAlertasJDBC;
import tds.gastos.persistencia.RepositorioGastosMemoria;
import tds.gastos.persistencia.RepositorioNotificacionesJDBC;

/** Las historias de B2 de punta a punta: controlador, dominio y SQLite. */
class ControladorB2Test {

    @TempDir
    Path carpeta;

    private final Categoria comida = Categoria.crear("Alimentación");
    private final Categoria juegos = Categoria.crear("Videojuegos");

    private RepositorioGastosMemoria gastos;
    private ControladorGastos controlador;

    @BeforeEach
    void preparar() {
        BaseDatos bd = new BaseDatos(carpeta.resolve("prueba.db"));
        gastos = new RepositorioGastosMemoria();
        controlador = new ControladorGastos(gastos, new RepositorioAlertasJDBC(bd), new RepositorioNotificacionesJDBC(bd));
    }

    /** Lo que hará el registro de gastos de B1: guardar el gasto y comprobar las alertas. */
    private List<Notificacion> registrar(String importe, LocalDate fecha, Categoria categoria) {
        Gasto gasto = new Gasto(new BigDecimal(importe), fecha, categoria, "");
        gastos.guardar(gasto);
        return controlador.comprobarAlertas(gasto);
    }

    @Test
    void laTablaSaleDelMasRecienteAlMasAntiguo() {
        registrar("5", LocalDate.of(2026, 7, 1), comida);
        registrar("7", LocalDate.of(2026, 8, 1), comida);
        registrar("6", LocalDate.of(2026, 7, 15), juegos);

        List<LocalDate> fechas = controlador.getGastos(FiltroGastos.todos()).stream().map(Gasto::getFecha).toList();

        assertEquals(List.of(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 7, 15), LocalDate.of(2026, 7, 1)), fechas);
        assertEquals(new BigDecimal("18.00"), controlador.getTotal(FiltroGastos.todos()));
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

        assertTrue(categorias.containsAll(Categoria.predefinidas()));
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
    void unLimiteNoPositivoNoSeGuarda() {
        assertThrows(IllegalArgumentException.class,
                () -> controlador.crearAlerta(new BigDecimal("-5"), new PeriodoMensual(), null));
        assertFalse(controlador.getAlertas().iterator().hasNext());
    }
}
