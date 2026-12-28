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

import tds.gastos.Configuracion;
import tds.gastos.ConfiguracionSQLiteImpl;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.FiltroGastos;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.Notificacion;
import tds.gastos.negocio.modelo.PeriodoMensual;
import tds.gastos.negocio.modelo.PeriodoSemanal;

/** La consulta y las alertas (HU-07 a HU-18) de punta a punta: controlador, dominio y SQLite. */
class ConsultaYAlertasTest {

    @TempDir
    Path carpeta;

    private final Categoria comida = new Categoria("Alimentación");
    private final Categoria juegos = new Categoria("Videojuegos");

    private ControladorGastos controlador;
    private ControladorAlertas alertas;

    @BeforeEach
    void preparar() {
        Configuracion configuracion = new ConfiguracionSQLiteImpl(carpeta.resolve("prueba.db"));
        controlador = configuracion.getControladorGastos();
        alertas = configuracion.getControladorAlertas();
        controlador.crearCategoria("Videojuegos");
    }

    /** Registra un gasto y devuelve los avisos nuevos que han quedado en el historial. */
    private List<Notificacion> registrar(String importe, LocalDate fecha, Categoria categoria) {
        int antes = alertas.getNotificaciones().size();
        controlador.registrarGasto(new BigDecimal(importe), fecha, categoria, "");
        List<Notificacion> despues = alertas.getNotificaciones();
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
        alertas.crearAlerta(new BigDecimal("100"), new PeriodoMensual(), null);
        LocalDate dia = LocalDate.of(2026, 12, 3);

        assertTrue(registrar("90", dia, comida).isEmpty());
        List<Notificacion> avisos = registrar("20", dia.plusDays(1), comida);

        assertEquals(1, avisos.size());
        assertTrue(avisos.get(0).getMensaje().contains("110,00"));
        assertTrue(registrar("5", dia.plusDays(2), comida).isEmpty(), "no se repite en el mismo mes");
        assertEquals(1, alertas.getNotificaciones().size(), "queda en el historial");
        assertEquals(1, alertas.getNumeroNoLeidas());
    }

    @Test
    void cadaAlertaAvisaPorSuCuenta() {
        alertas.crearAlerta(new BigDecimal("50"), new PeriodoSemanal(), null);
        alertas.crearAlerta(new BigDecimal("30"), new PeriodoMensual(), juegos);

        List<Notificacion> avisos = registrar("60", LocalDate.of(2026, 12, 2), juegos);

        assertEquals(2, avisos.size());
    }

    @Test
    void alBorrarLaAlertaDejaDeAvisarPeroElHistorialSigue() {
        Alerta alerta = alertas.crearAlerta(new BigDecimal("10"), new PeriodoSemanal(), null);
        registrar("20", LocalDate.of(2026, 12, 1), comida);

        alertas.borrarAlerta(alerta);

        assertTrue(alertas.getAlertas().isEmpty());
        assertTrue(registrar("20", LocalDate.of(2026, 12, 8), comida).isEmpty(), "otra semana, pero ya no hay alerta");
        assertEquals(1, alertas.getNotificaciones().size());
    }

    @Test
    void abrirUnaNotificacionLaMarcaComoLeida() {
        alertas.crearAlerta(new BigDecimal("10"), new PeriodoSemanal(), null);
        registrar("20", LocalDate.of(2026, 12, 1), comida);
        Notificacion n = alertas.getNotificaciones().get(0);

        alertas.marcarLeida(n);

        assertTrue(alertas.getNotificaciones().get(0).isLeida());
        assertEquals(0, alertas.getNumeroNoLeidas());
    }

    @Test
    void elGastoNuevoNoSeCuentaDosVecesAlLeerloDeLaBaseDeDatos() {
        alertas.crearAlerta(new BigDecimal("100"), new PeriodoMensual(), null);

        // 60 no supera 100. Si se sumara también la copia leída de SQLite, serían 120 y avisaría
        assertTrue(registrar("60", LocalDate.of(2026, 12, 3), comida).isEmpty());
    }

    private int avisosAlModificar(Gasto gasto, String importe, LocalDate fecha, Categoria categoria) {
        int antes = alertas.getNotificaciones().size();
        controlador.modificarGasto(gasto.getId(), new BigDecimal(importe), fecha, categoria, "");
        return alertas.getNotificaciones().size() - antes;
    }

    @Test
    void modificarUnGastoAvisaSoloSiConEsoSeSuperaElLimite() {
        alertas.crearAlerta(new BigDecimal("100"), new PeriodoMensual(), comida);
        LocalDate dia = LocalDate.of(2026, 12, 3);
        registrar("60", dia, comida);
        Gasto otro = controlador.registrarGasto(new BigDecimal("10"), dia, comida, "");

        assertEquals(0, avisosAlModificar(otro, "40", dia, comida), "100 justos no superan el límite");
        assertEquals(1, avisosAlModificar(otro, "50", dia, comida), "110 sí");
        assertEquals(0, avisosAlModificar(otro, "70", dia, comida), "ya estaba superado");
        assertEquals(0, avisosAlModificar(otro, "70", dia, juegos), "ya no es de la categoría vigilada");
        assertEquals(1, avisosAlModificar(otro, "70", dia, comida), "vuelve a serlo y se supera otra vez");
    }

    @Test
    void unaAlertaDeUnaCategoriaQueNoExisteNoSeGuarda() {
        assertThrows(DatoInvalidoException.class,
                () -> alertas.crearAlerta(BigDecimal.TEN, new PeriodoMensual(), new Categoria("Inventada")));
        assertTrue(alertas.getAlertas().isEmpty());
    }

    @Test
    void unLimiteNoPositivoNoSeGuarda() {
        assertThrows(DatoInvalidoException.class,
                () -> alertas.crearAlerta(new BigDecimal("-5"), new PeriodoMensual(), null));
        assertFalse(alertas.getAlertas().iterator().hasNext());
    }
}
