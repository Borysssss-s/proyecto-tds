package tds.gastos.negocio.controladores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.Configuracion;
import tds.gastos.ConfiguracionSQLiteImpl;
import tds.gastos.adapters.importacion.ErrorImportacion;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.Persona;
import tds.gastos.negocio.modelo.RepartoEquitativo;

/** HU-23 de punta a punta, con SQLite y con el fichero de ejemplo del Aula Virtual. */
class ControladorImportacionTest {

    private static final String CABECERA = "Date,Account,Category,Subcategory,Note,Payer,Amount,Currency";

    @TempDir
    Path carpeta;

    private Configuracion configuracion;
    private ControladorImportacion controlador;

    @BeforeEach
    void preparar() {
        configuracion = new ConfiguracionSQLiteImpl(carpeta.resolve("prueba.db"));
        controlador = configuracion.getControladorImportacion();
    }

    private static Path ejemplo() throws Exception {
        return Path.of(ControladorImportacionTest.class.getResource("/tds-ejemplo-datos-gastos.csv").toURI());
    }

    private Path fichero(String... lineas) throws Exception {
        return Files.write(carpeta.resolve("gastos.csv"), List.of(lineas));
    }

    private void crearCuenta(String nombre, String... personas) {
        configuracion.getControladorCuentas().crearCuenta(nombre, Stream.of(personas).map(Persona::new).toList(),
                new RepartoEquitativo());
    }

    @Test
    void elFicheroDeEjemploImportaLosPersonalesYAvisaDeLasCuentasQueNoExisten() throws Exception {
        ResultadoImportacion resultado = controlador.importar(ejemplo());

        assertEquals(11, resultado.getPersonales());
        assertEquals(0, resultado.getCompartidos());
        assertEquals(18, resultado.getAvisos().size());
        assertEquals("Línea 3: no existe la cuenta \"Compartida 1\"", resultado.getAvisos().get(0));

        ControladorGastos gastos = configuracion.getControladorGastos();
        assertEquals(11, gastos.getGastos().size());
        assertEquals(new BigDecimal("119.68"), gastos.getTotal(gastos.getGastos()));
        assertEquals(LocalDate.of(2022, 3, 2), gastos.getGastos().get(0).getFecha());
        assertEquals("Desayuno en cafetería (con tarjeta)", gastos.getGastos().get(0).getDescripcion());
        assertTrue(gastos.getCategorias().contains(new Categoria("Gasolina")), "las categorías nuevas se crean");
    }

    @Test
    void siLasCuentasExistenTambienSeImportanSusGastos() throws Exception {
        crearCuenta("Compartida 1", "Anthony", "Stephani", "Mark");
        crearCuenta("Compartida 2", "Me", "Bob", "Greta", "Paco", "Betty");

        ResultadoImportacion resultado = controlador.importar(ejemplo());

        assertEquals(11, resultado.getPersonales());
        assertEquals(18, resultado.getCompartidos());
        assertTrue(resultado.getAvisos().isEmpty());
        BigDecimal suma = configuracion.getControladorCuentas().getCuentas().get(0).getSaldos().values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("0.00"), suma);
    }

    @Test
    void unPagadorQueNoEsDeLaCuentaSeSaltaYSeAvisa() throws Exception {
        crearCuenta("Piso", "Ana", "Luis");

        ResultadoImportacion resultado = controlador.importar(fichero(CABECERA,
                "3/2/2022 10:11,Piso,efectivo,Comida,Pan,Ana,2.00,EUR",
                "3/2/2022 10:11,Piso,efectivo,Comida,Pan,Bob,2.00,EUR"));

        assertEquals(1, resultado.getCompartidos());
        assertEquals(List.of("Línea 3: Bob no es de la cuenta \"Piso\""), resultado.getAvisos());
    }

    @Test
    void unaLineaMalaHaceQueNoSeImporteNada() throws Exception {
        Path malo = fichero(CABECERA,
                "3/2/2022 10:11,Personal,efectivo,Categoría nueva,Pan,Me,2.00,EUR",
                "3/2/2022 10:11,Personal,efectivo,Comida,Pan,Me,dos euros,EUR");

        ErrorImportacion error = assertThrows(ErrorImportacion.class, () -> controlador.importar(malo));

        assertEquals("Línea 3: el importe 'dos euros' no es un número", error.getMessage());
        assertTrue(configuracion.getControladorGastos().getGastos().isEmpty());
        assertTrue(!configuracion.getControladorGastos().getCategorias().contains(new Categoria("Categoría nueva")));
    }

    /** El fallo llega cuando ya se han guardado gastos: la transacción tiene que deshacerlos. */
    @Test
    void siFallaAlGuardarSeDeshaceLoYaGuardado() throws Exception {
        configuracion.getControladorGastos().addGastoListener(new GastoListener() {
            @Override
            public void gastoRegistrado(Gasto gasto) {
                if (gasto.getDescripcion().startsWith("segundo")) {
                    throw new IllegalStateException("fallo a mitad");
                }
            }

            @Override
            public void gastoModificado(Gasto antes, Gasto despues) {
                // la importación no modifica gastos
            }
        });
        Path dos = fichero(CABECERA,
                "3/2/2022 10:11,Personal,efectivo,Categoría nueva,primero,Me,2.00,EUR",
                "3/2/2022 10:11,Personal,efectivo,Comida,segundo,Me,2.00,EUR");

        assertThrows(IllegalStateException.class, () -> controlador.importar(dos));

        assertTrue(configuracion.getControladorGastos().getGastos().isEmpty());
        assertEquals(Categoria.getPredefinidas().size(), configuracion.getControladorGastos().getCategorias().size());
    }
}
