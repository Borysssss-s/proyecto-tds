package tds.gastos.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import tds.gastos.App;
import tds.gastos.ConfiguracionPrueba;
import tds.gastos.dominio.Categoria;
import tds.gastos.dominio.Gasto;
import tds.gastos.dominio.PeriodoMensual;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.persistencia.BaseDatos;
import tds.gastos.persistencia.RepositorioAlertasJDBC;
import tds.gastos.persistencia.RepositorioGastosMemoria;
import tds.gastos.persistencia.RepositorioNotificacionesJDBC;

/**
 * Comprueba que los FXML cargan con sus controladores y muestran los datos.
 * No abre ninguna ventana: solo arranca JavaFX y construye las escenas en memoria.
 */
class VentanasTest {

    @TempDir
    Path carpeta;

    @BeforeAll
    static void arrancarJavaFX() {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException yaArrancado) {
            // otra prueba lo arrancó antes
        }
    }

    @BeforeEach
    void datos() {
        BaseDatos bd = new BaseDatos(carpeta.resolve("prueba.db"));
        RepositorioGastosMemoria gastos = new RepositorioGastosMemoria();
        gastos.guardar(new Gasto(new BigDecimal("12.5"), LocalDate.of(2026, 7, 3), Categoria.crear("Transporte"), "tren"));
        gastos.guardar(new Gasto(new BigDecimal("30"), LocalDate.of(2026, 8, 20), Categoria.crear("Ocio"), "cine"));
        ControladorGastos controlador = new ControladorGastos(gastos, new RepositorioAlertasJDBC(bd),
                new RepositorioNotificacionesJDBC(bd));
        controlador.crearAlerta(new BigDecimal("100"), new PeriodoMensual(), null);
        ConfiguracionPrueba.instalar(controlador);
    }

    /** Ejecuta en el hilo de JavaFX y espera el resultado. */
    private static <T> T enHiloFX(Callable<T> tarea) throws Exception {
        FutureTask<T> futura = new FutureTask<>(tarea);
        Platform.runLater(futura);
        return futura.get(20, TimeUnit.SECONDS);
    }

    @Test
    void laVentanaPrincipalCargaConSusDosPestanas() throws Exception {
        Parent raiz = enHiloFX(() -> FXMLLoader.load(App.class.getResource("VentanaPrincipal.fxml")));
        assertNotNull(raiz);
    }

    @Test
    void laConsultaMuestraLosGastosYLasGraficas() throws Exception {
        ConsultaController consulta = enHiloFX(() -> {
            FXMLLoader cargador = new FXMLLoader(App.class.getResource("Consulta.fxml"));
            cargador.load();
            return cargador.getController();
        });
        assertEquals(2, consulta.getFilasTabla().size());
        assertEquals("cine", consulta.getFilasTabla().get(0).getDescripcion(), "el más reciente primero");
        assertEquals(2, consulta.getSectoresGraficaCircular());
        assertTrue(consulta.getTituloCalendario().startsWith("Agosto 2026"), "el calendario abre en el mes más reciente");
        assertTrue(consulta.getTituloCalendario().endsWith("30.00 €"));
    }

    @Test
    void lasAlertasMuestranLaGuardada() throws Exception {
        AlertasController alertas = enHiloFX(() -> {
            FXMLLoader cargador = new FXMLLoader(App.class.getResource("Alertas.fxml"));
            cargador.load();
            return cargador.getController();
        });
        assertEquals(1, alertas.getAlertasMostradas().size());
    }
}
