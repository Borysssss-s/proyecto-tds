package tds.gastos.negocio.controladores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import tds.gastos.adapters.repository.CategoriaRepository;
import tds.gastos.adapters.repository.GastoRepository;
import tds.gastos.adapters.repository.impl.AlertaRepositoryMemoryImpl;
import tds.gastos.adapters.repository.impl.CategoriaRepositoryMemoryImpl;
import tds.gastos.adapters.repository.impl.GastoRepositoryMemoryImpl;
import tds.gastos.adapters.repository.impl.NotificacionRepositoryMemoryImpl;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.Gasto;

/*
 *  El controlador se prueba con repositorios en memoria. Así se comprueba su lógica sin depender de SQLite.
 *  "Alimentación" y "Transporte" son categorías predefinidas, que el controlador carga al crearse.
 */
public class ControladorGastosTest {
	
	private static final LocalDate HOY = LocalDate.of(2026, 12, 24);
	
	private ControladorGastos controlador;
	
	private final Categoria comida = new Categoria("Alimentación");
	
	private final Categoria transporte = new Categoria("Transporte");
	
	@BeforeEach
	void preparar() {
		controlador = new ControladorGastos(new GastoRepositoryMemoryImpl(), new CategoriaRepositoryMemoryImpl(),
				new AlertaRepositoryMemoryImpl(), new NotificacionRepositoryMemoryImpl());
	}

	private Gasto registrar(String importe, LocalDate fecha, Categoria categoria, String descripcion) {
		return controlador.registrarGasto(new BigDecimal(importe), fecha, categoria, descripcion);
	}

	/* Comprueba que lanza DatoInvalidoException y que señala el campo esperado */
	private static void assertCampo(String campo, Executable accion) {
		DatoInvalidoException error = assertThrows(DatoInvalidoException.class, accion);
		assertEquals(campo, error.getCampo());
	}

	@Test
	void alCrearseCargaLasCategoriasPredefinidas() {
		assertEquals(Categoria.getPredefinidas().size(), controlador.getCategorias().size());
		assertTrue(controlador.getCategorias().contains(new Categoria("transporte")));
	}

	@Test
	void variosControladoresSobreLosMismosRepositoriosNoDuplicanLasPredefinidas() {
		GastoRepository gastos = new GastoRepositoryMemoryImpl();
		CategoriaRepository categorias = new CategoriaRepositoryMemoryImpl();
		new ControladorGastos(gastos, categorias, new AlertaRepositoryMemoryImpl(), new NotificacionRepositoryMemoryImpl());

		ControladorGastos segundo = new ControladorGastos(gastos, categorias, new AlertaRepositoryMemoryImpl(), new NotificacionRepositoryMemoryImpl());

		assertEquals(Categoria.getPredefinidas().size(), segundo.getCategorias().size());
	}

	@Test
	void registrarGastoLoGuardaConId() {
		Gasto gasto = registrar("10", HOY, comida, "pizza");

		assertTrue(gasto.getId() > 0);
		assertEquals(1, controlador.getGastos().size());
		assertEquals("pizza", controlador.buscarGasto(gasto.getId()).orElseThrow().getDescripcion());
	}

	@Test
	void registrarGastoConImporteInvalidoSeñalaElCampoYNoGuardaNada() {
		assertCampo("importe", () -> registrar("0", HOY, comida, ""));
		assertCampo("importe", () -> registrar("-5", HOY, comida, ""));

		assertTrue(controlador.getGastos().isEmpty());
	}

	@Test
	void registrarGastoConCategoriaQueNoExisteSeñalaElCampo() {
		assertCampo("categoría", () -> registrar("10", HOY, new Categoria("Inventada"), ""));
	}

	@Test
	void modificarGastoCambiaLosDatosYConservaElId() {
		Gasto gasto = registrar("10", HOY, comida, "pizza");

		Gasto modificado = controlador.modificarGasto(gasto.getId(), new BigDecimal("12.50"), HOY.plusDays(1), transporte, "taxi");

		assertEquals(gasto.getId(), modificado.getId());
		Gasto leido = controlador.buscarGasto(gasto.getId()).orElseThrow();
		assertEquals(new BigDecimal("12.50"), leido.getImporte());
		assertEquals(transporte, leido.getCategoria());
		assertEquals("taxi", leido.getDescripcion());
		assertEquals(1, controlador.getGastos().size());
	}

	@Test
	void modificarUnGastoQueYaNoExisteLanzaDatoInvalido() {
		assertCampo("gasto", () -> controlador.modificarGasto(999, new BigDecimal("5"), HOY, comida, ""));
	}

	@Test
	void modificarConDatosInvalidosNoCambiaNada() {
		Gasto gasto = registrar("10", HOY, comida, "pizza");

		assertCampo("importe", () -> controlador.modificarGasto(gasto.getId(), new BigDecimal("-1"), HOY, comida, "x"));

		assertEquals(new BigDecimal("10.00"), controlador.buscarGasto(gasto.getId()).orElseThrow().getImporte());
	}

	@Test
	void modificarSinIndicarElIdLanzaExcepcion() {
		assertThrows(IllegalArgumentException.class,
				() -> controlador.modificarGasto(Gasto.SIN_GUARDAR, new BigDecimal("5"), HOY, comida, ""));
	}

	@Test
	void borrarGastoLoElimina() {
		Gasto gasto = registrar("10", HOY, comida, "pizza");

		controlador.borrarGasto(gasto.getId());

		assertTrue(controlador.getGastos().isEmpty());
	}

	@Test
	void borrarDosVecesElMismoGastoLanzaDatoInvalido() {
		Gasto gasto = registrar("10", HOY, comida, "pizza");
		controlador.borrarGasto(gasto.getId());

		assertCampo("gasto", () -> controlador.borrarGasto(gasto.getId()));
	}

	@Test
	void getGastosDevuelveLosMasRecientesPrimero() {
		Gasto viejo = registrar("1", HOY.minusDays(5), comida, "viejo");
		Gasto primeroDeHoy = registrar("2", HOY, comida, "hoy 1");
		Gasto segundoDeHoy = registrar("3", HOY, comida, "hoy 2");

		assertEquals(List.of(segundoDeHoy, primeroDeHoy, viejo), controlador.getGastos());
	}

	@Test
	void getGastosConFiltroSoloDevuelveLosQueLoCumplen() {
		registrar("1", HOY, comida, "a");
		Gasto taxi = registrar("2", HOY, transporte, "b");

		List<Gasto> deTransporte = controlador.getGastos(gasto -> gasto.getCategoria().equals(transporte));

		assertEquals(List.of(taxi), deTransporte);
	}

	@Test
	void getGastosConFiltroNullLanzaExcepcion() {
		assertThrows(NullPointerException.class, () -> controlador.getGastos(null));
	}

	@Test
	void laListaDeGastosNoSePuedeModificar() {
		registrar("1", HOY, comida, "a");

		assertThrows(UnsupportedOperationException.class, () -> controlador.getGastos().clear());
	}

	@Test
	void crearCategoriaLaGuardaSinEspaciosSobrantes() {
		Categoria creada = controlador.crearCategoria("  Videojuegos ");

		assertEquals("Videojuegos", creada.getNombre());
		assertTrue(controlador.getCategorias().contains(new Categoria("videojuegos")));
	}

	@Test
	void crearUnaCategoriaRepetidaIgnorandoMayusculasLanzaDatoInvalido() {
		assertCampo("categoría", () -> controlador.crearCategoria("TRANSPORTE"));
	}

	@Test
	void crearUnaCategoriaVaciaLanzaDatoInvalido() {
		assertCampo("categoría", () -> controlador.crearCategoria("   "));
	}

	@Test
	void getTotalSumaLosImportes() {
		registrar("10.50", HOY, comida, "a");
		registrar("0.25", HOY, comida, "b");
		registrar("3", HOY, transporte, "c");

		assertEquals(new BigDecimal("13.75"), controlador.getTotal(controlador.getGastos()));
	}

	@Test
	void getTotalDeUnaListaVaciaEsCero() {
		assertEquals(new BigDecimal("0.00"), controlador.getTotal(List.of()));
	}

	@Test
	void getTotalDeLosGastosFiltradosSoloSumaLosFiltrados() {
		registrar("10", HOY, comida, "a");
		registrar("4.50", HOY, transporte, "b");

		BigDecimal totalTransporte = controlador.getTotal(controlador.getGastos(gasto -> gasto.getCategoria().equals(transporte)));

		assertEquals(new BigDecimal("4.50"), totalTransporte);
	}

	@Test
	void getTotalConListaNullLanzaExcepcion() {
		assertThrows(NullPointerException.class, () -> controlador.getTotal(null));
	}
}
