package tds.gastos.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.stage.Window;
import tds.gastos.App;
import tds.gastos.Configuracion;
import tds.gastos.ConfiguracionPrueba;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.PeriodoMensual;
import tds.gastos.negocio.modelo.Persona;
import tds.gastos.negocio.modelo.RepartoEquitativo;
import tds.gastos.negocio.controladores.ControladorGastos;

/**
 * Comprueba que los FXML cargan con sus controladores y muestran los datos.
 * No abre la ventana principal: construye las escenas en memoria. Los diálogos sí se abren, y se cierran solos.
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
        // Si no, JavaFX se apagaría al cerrar el primer diálogo y las demás pruebas no podrían seguir
        Platform.setImplicitExit(false);
    }

    @BeforeEach
    void datos() {
        Configuracion configuracion = ConfiguracionPrueba.instalar(carpeta.resolve("prueba.db"));
        ControladorGastos controlador = configuracion.getControladorGastos();
        controlador.crearCategoria("Ocio");
        controlador.registrarGasto(new BigDecimal("12.5"), LocalDate.of(2026, 7, 3), new Categoria("Transporte"), "tren");
        controlador.registrarGasto(new BigDecimal("30"), LocalDate.of(2026, 8, 20), new Categoria("Ocio"), "cine");
        configuracion.getControladorAlertas().crearAlerta(new BigDecimal("100"), new PeriodoMensual(), null);
    }

    /** Ejecuta en el hilo de JavaFX y espera el resultado. */
    private static <T> T enHiloFX(Callable<T> tarea) throws Exception {
        FutureTask<T> futura = new FutureTask<>(tarea);
        Platform.runLater(futura);
        return futura.get(20, TimeUnit.SECONDS);
    }

    private static <T> T cargar(String fxml) throws Exception {
        return enHiloFX(() -> {
            FXMLLoader cargador = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
            cargador.load();
            return cargador.getController();
        });
    }

    /** Lee y cierra los diálogos que haya abiertos. */
    private static List<String> cerrarDialogos() throws Exception {
        return enHiloFX(() -> List.copyOf(Window.getWindows()).stream()
                .filter(w -> w.getScene() != null && w.getScene().getRoot() instanceof DialogPane)
                .map(w -> {
                    DialogPane panel = (DialogPane) w.getScene().getRoot();
                    w.hide();
                    return panel.getHeaderText() + "\n" + panel.getContentText();
                })
                .toList());
    }

    @Test
    void laVentanaPrincipalCargaYSePuedeEntrarEnTodasLasPestanas() throws Exception {
        VentanaPrincipalController ventana = cargar("VentanaPrincipal");
        for (int i = 0; i < 4; i++) {
            int pestana = i;
            enHiloFX(() -> {
                ventana.elegirPestana(pestana);
                return null;
            });
        }
        assertEquals("Alertas y notificaciones", ventana.getTituloAlertas());
    }

    @Test
    void laConsultaMuestraLosGastosYLasGraficas() throws Exception {
        ConsultaController consulta = cargar("Consulta");
        assertEquals(2, consulta.getFilasTabla().size());
        assertEquals("cine", consulta.getFilasTabla().get(0).getDescripcion(), "el más reciente primero");
        assertEquals(2, consulta.getSectoresGraficaCircular());
        assertTrue(consulta.getTituloCalendario().startsWith("Agosto 2026"), "el calendario abre en el mes más reciente");
        assertTrue(consulta.getTituloCalendario().endsWith("30,00 €"));
    }

    @Test
    void losFiltrosDeLaVentanaSeCombinan() throws Exception {
        ConsultaController consulta = cargar("Consulta");
        Categoria transporte = new Categoria("Transporte");

        assertEquals(List.of("tren"), filtrar(consulta, List.of(Month.JULY), List.of(), null, null));
        assertEquals(List.of(), filtrar(consulta, List.of(Month.AUGUST), List.of(transporte), null, null));
        assertEquals(List.of("tren"),
                filtrar(consulta, List.of(Month.JULY, Month.AUGUST), List.of(transporte), null, null));
        assertEquals(List.of("cine"), filtrar(consulta, List.of(), List.of(), LocalDate.of(2026, 8, 1), null));

        // HU-12: con las fechas al revés avisa y no filtra
        List<String> alReves = filtrar(consulta, List.of(), List.of(), LocalDate.of(2026, 8, 1), LocalDate.of(2026, 7, 1));
        assertEquals(2, alReves.size());
        assertEquals("La fecha de inicio es posterior a la de fin", consulta.getError());
    }

    private static List<String> filtrar(ConsultaController consulta, List<Month> meses, List<Categoria> categorias,
            LocalDate desde, LocalDate hasta) throws Exception {
        return enHiloFX(() -> {
            consulta.elegirYAplicar(meses, categorias, desde, hasta);
            return consulta.getFilasTabla().stream().map(Gasto::getDescripcion).toList();
        });
    }

    @Test
    void lasAlertasMuestranLaGuardada() throws Exception {
        AlertasController alertas = cargar("Alertas");
        assertEquals(1, alertas.getAlertasMostradas().size());
    }

    @Test
    void elFormularioRegistraUnGastoYVuelveAQuedarVacio() throws Exception {
        GastosController gastos = cargar("Gastos");
        enHiloFX(() -> {
            gastos.getFormulario().escribirYGuardar("7,25", "28/12/2026", new Categoria("Ocio"), "bolos", null);
            return null;
        });

        assertEquals("", gastos.getFormulario().getError());
        assertEquals(3, gastos.getFilas().size());
        assertEquals("bolos", gastos.getFilas().get(0).getDescripcion());
        assertEquals("Nuevo gasto", gastos.getFormulario().getTitulo());
    }

    @Test
    void elDesplegableVuelveAMostrarSuAyudaAlVaciarse() throws Exception {
        List<String> textos = enHiloFX(() -> {
            ComboBox<Categoria> desplegable = new ComboBox<>();
            desplegable.setPromptText("Elige una");
            Campos.desplegable(desplegable);
            new Scene(desplegable);
            desplegable.applyCss();
            desplegable.getItems().add(new Categoria("Ocio"));

            desplegable.setValue(new Categoria("Ocio"));
            String elegida = desplegable.getButtonCell().getText();
            desplegable.setValue(null);
            return List.of(elegida, desplegable.getButtonCell().getText());
        });
        assertEquals(List.of("Ocio", "Elige una"), textos);
    }

    @Test
    void elFormularioSenalaElErrorYNoGuardaNada() throws Exception {
        GastosController gastos = cargar("Gastos");
        FormularioGastoController formulario = gastos.getFormulario();
        assertEquals("El importe debe ser positivo", errorAlGuardar(formulario, "-3", "28/12/2026", new Categoria("Ocio")));
        assertEquals("El importe es obligatorio", errorAlGuardar(formulario, "", "28/12/2026", new Categoria("Ocio")));
        assertEquals("La categoría es obligatoria", errorAlGuardar(formulario, "3", "28/12/2026", null));
        assertTrue(errorAlGuardar(formulario, "3", "31/02/2026", new Categoria("Ocio")).contains("no es una fecha"));
        assertEquals(2, gastos.getFilas().size());
    }

    private static String errorAlGuardar(FormularioGastoController formulario, String importe, String fecha,
            Categoria categoria) throws Exception {
        return enHiloFX(() -> {
            formulario.escribirYGuardar(importe, fecha, categoria, "", null);
            return formulario.getError();
        });
    }

    @Test
    void modificarYBorrarDesdeLaTabla() throws Exception {
        GastosController gastos = cargar("Gastos");
        String titulo = enHiloFX(() -> {
            gastos.elegirYModificar(0);
            String enEdicion = gastos.getFormulario().getTitulo();
            gastos.getFormulario().escribirYGuardar("31", "20/08/2026", new Categoria("Ocio"), "teatro", null);
            return enEdicion;
        });
        assertEquals("Modificar gasto", titulo);
        assertEquals(2, gastos.getFilas().size());
        assertEquals("teatro", gastos.getFilas().get(0).getDescripcion());

        enHiloFX(() -> {
            gastos.borrar(gastos.getFilas().get(0));
            return null;
        });
        assertEquals(1, gastos.getFilas().size());
    }

    @Test
    void alSuperarUnLimiteSaleUnAvisoYLaPestanaDiceCuantosHay() throws Exception {
        VentanaPrincipalController ventana = cargar("VentanaPrincipal");
        enHiloFX(() -> {
            ventana.getGastosController().getFormulario()
                    .escribirYGuardar("80", "21/08/2026", new Categoria("Ocio"), "concierto", null);
            return null;
        });

        List<String> dialogos = cerrarDialogos();
        assertEquals(1, dialogos.size());
        assertTrue(dialogos.get(0).contains("Superado el límite mensual de 100,00 €: llevas 110,00 €"));
        assertEquals("Alertas y notificaciones (1)", ventana.getTituloAlertas());
    }

    @Test
    void importarMuestraElResultadoOLasLineasMalas() throws Exception {
        VentanaPrincipalController ventana = cargar("VentanaPrincipal");
        String cabecera = "Date,Account,Category,Subcategory,Note,Payer,Amount,Currency";
        Path bueno = Files.write(carpeta.resolve("bueno.csv"),
                List.of(cabecera, "3/2/2022 10:11,Personal,efectivo,Comida,Pan,Me,2.00,EUR"));
        Path malo = Files.write(carpeta.resolve("malo.csv"), List.of(cabecera, "esto no es un gasto"));

        enHiloFX(() -> {
            ventana.importar(malo);
            return null;
        });
        assertTrue(cerrarDialogos().get(0).startsWith("No se ha importado ningún gasto\nLínea 2"));

        enHiloFX(() -> {
            ventana.importar(bueno);
            return null;
        });
        assertTrue(cerrarDialogos().get(0).contains("Gastos personales: 1"));
        assertEquals(3, ventana.getGastosController().getFilas().size());
    }

    @Test
    void laNuevaCuentaCompruebaLosPorcentajes() throws Exception {
        NuevaCuentaController nueva = cargar("NuevaCuenta");
        boolean creada = enHiloFX(() -> {
            nueva.escribir("Viaje", true, List.of(new String[] {"Raquel", "50"}, new String[] {"Luis", "40"}));
            return nueva.crear();
        });
        assertFalse(creada);
        assertEquals("Los porcentajes deben sumar 100 y suman 90", nueva.getError());

        creada = enHiloFX(() -> {
            nueva.escribir("Viaje", true, List.of(new String[] {"Raquel", "60"}, new String[] {"Luis", "40"}));
            return nueva.crear();
        });
        assertTrue(creada);
        assertEquals("Viaje", nueva.getCuentaCreada().orElseThrow().getNombre());
    }

    @Test
    void alRegistrarUnGastoCompartidoCambianLosSaldos() throws Exception {
        Persona raquel = new Persona("Raquel");
        Persona luis = new Persona("Luis");
        Configuracion.getInstancia().getControladorCuentas()
                .crearCuenta("Piso", List.of(raquel, luis), new RepartoEquitativo());
        CuentasController cuentas = cargar("Cuentas");

        String sinPagador = enHiloFX(() -> {
            cuentas.getFormulario().escribirYGuardar("30", "28/12/2026", new Categoria("Ocio"), "", null);
            return cuentas.getFormulario().getError();
        });
        assertEquals("Hay que indicar quién ha pagado", sinPagador);

        enHiloFX(() -> {
            cuentas.getFormulario().escribirYGuardar("30", "28/12/2026", new Categoria("Ocio"), "", raquel);
            return null;
        });
        assertEquals(Map.of(raquel, new BigDecimal("15.00"), luis, new BigDecimal("-15.00")),
                cuentas.getSaldosMostrados());
    }
}
