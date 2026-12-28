package tds.gastos.consola;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

import tds.gastos.Configuracion;
import tds.gastos.ConfiguracionMemoriaImpl;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.PeriodoMensual;

/** HU-06: se escriben comandos como los escribiría el usuario y se mira lo que contesta. */
class ConsolaTest {

    private final Configuracion configuracion = new ConfiguracionMemoriaImpl();
    private final ControladorGastos gastos = configuracion.getControladorGastos();

    private String escribir(String... lineas) {
        return escribir(StandardCharsets.UTF_8, lineas);
    }

    private String escribir(Charset codificacion, String... lineas) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        new Consola(gastos, configuracion.getControladorAlertas(), new PrintStream(salida, true, codificacion))
                .atender(new Scanner(String.join("\n", lineas)));
        return salida.toString(codificacion);
    }

    @Test
    void registrarGuardaElGastoYLoConfirma() {
        String respuesta = escribir("registrar 12,50 28/12/2026 Transporte tren a Madrid");

        assertTrue(respuesta.contains("Gasto registrado: [1] 28/12/2026 | 12,50 € | Transporte | tren a Madrid"));
        Gasto gasto = gastos.getGastos().get(0);
        assertEquals(new BigDecimal("12.50"), gasto.getImporte());
        assertEquals(LocalDate.of(2026, 12, 28), gasto.getFecha());
    }

    @Test
    void laFechaPuedeSerHoyYLaCategoriaIrEntreComillas() {
        gastos.crearCategoria("Ocio nocturno");

        escribir("registrar 5 hoy \"ocio nocturno\"");

        assertEquals(LocalDate.now(), gastos.getGastos().get(0).getFecha());
        assertEquals(new Categoria("Ocio nocturno"), gastos.getGastos().get(0).getCategoria());
    }

    @Test
    void modificarSinDescripcionConservaLaQueTenia() {
        escribir("registrar 12,50 28/12/2026 Transporte tren", "modificar 1 20 27/12/2026 Salud");

        Gasto gasto = gastos.buscarGasto(1).orElseThrow();
        assertEquals(new BigDecimal("20.00"), gasto.getImporte());
        assertEquals("tren", gasto.getDescripcion());
        assertEquals(new Categoria("Salud"), gasto.getCategoria());
    }

    @Test
    void borrarQuitaElGasto() {
        String respuesta = escribir("registrar 5 hoy Salud", "borrar 1", "listar");

        assertTrue(gastos.getGastos().isEmpty());
        assertTrue(respuesta.contains("Gasto 1 borrado."));
        assertTrue(respuesta.contains("Todavía no hay gastos."));
    }

    @Test
    void unComandoQueNoExisteMuestraLaAyuda() {
        String respuesta = escribir("comprar pan");

        assertTrue(respuesta.contains("no existe el comando \"comprar\""));
        assertTrue(respuesta.contains("registrar <importe> <fecha> <categoría>"));
    }

    @Test
    void unDatoIncorrectoMuestraElErrorYElUsoYNoGuardaNada() {
        String uso = "Uso: registrar <importe>";
        assertTrue(escribir("registrar 5").contains("faltan datos"));
        assertTrue(escribir("registrar -5 hoy Salud").contains("El importe debe ser positivo"));
        assertTrue(escribir("registrar 5 31/02/2026 Salud").contains("no es una fecha"));
        assertTrue(escribir("registrar 5 hoy Inventada").contains("no existe"));
        assertTrue(escribir("registrar cinco hoy Salud").contains(uso));
        assertTrue(escribir("borrar uno").contains("no es un identificador"));
        assertTrue(escribir("borrar 7").contains("El gasto ya no existe"));
        assertTrue(gastos.getGastos().isEmpty());
    }

    @Test
    void siSeSuperaUnLimiteLoAvisa() {
        configuracion.getControladorAlertas().crearAlerta(new BigDecimal("100"), new PeriodoMensual(), null);

        assertFalse(escribir("registrar 90 1/12/2026 Salud").contains("AVISO"));
        assertTrue(escribir("registrar 20 2/12/2026 Salud")
                .contains("AVISO: Superado el límite mensual de 100,00 €: llevas 110,00 €"));
    }

    @Test
    void salirTerminaSinEjecutarLoQueVieneDetras() {
        escribir("salir", "registrar 5 hoy Salud");
        assertTrue(gastos.getGastos().isEmpty());
    }

    @Test
    void ejecutarDiceSiHaIdoBien() {
        Consola consola = new Consola(gastos, configuracion.getControladorAlertas(),
                new PrintStream(new ByteArrayOutputStream()));
        assertTrue(consola.ejecutar(List.of("registrar", "5", "hoy", "Salud", "con espacios")));
        assertEquals("con espacios", gastos.getGastos().get(0).getDescripcion());
        assertFalse(consola.ejecutar(List.of("borrar", "99")));
    }

    @Test
    void enUnaConsolaSinElSimboloDelEuroEscribeEUR() {
        assertTrue(escribir(Charset.forName("IBM850"), "registrar 5 hoy Salud").contains("5,00 EUR"));
    }
}
