package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tds.gastos.adapters.repository.GastoRepository;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Gasto;


/*
 *  Pruebas del contrato de GastoRepository. Son abstractas, es decir, las ejecutan, una por implementación,
 *  GastoRepositoryMemoryImplTest y GastoRepositorySQLiteImplTest.
 */
abstract class GastoRepositoryTest {
	
	protected static final LocalDate HOY = LocalDate.of(2026, 12, 24);
	
	protected final Categoria comida = new Categoria("Comida");
	protected GastoRepository repositorio;
	
	/* Cada implementación crea un repositorio vacío, dejando guardada la categoría "comida" si lo necesita. */
	protected abstract GastoRepository crearRepositorio();
	
	@BeforeEach
	void preparar() {
		repositorio = crearRepositorio();
	}
	
	protected Gasto nuevo(String importe, String descripcion) {
		return new Gasto(new BigDecimal(importe), HOY, comida, descripcion);
	}
	
	@Test
	void addGastoAsignaIdYNoModificaElOriginal() {
		Gasto original = nuevo("10", "pizza");
		
		Gasto guardado = repositorio.addGasto(original);
		
		assertTrue(guardado.getId() > 0);
		assertEquals(Gasto.SIN_GUARDAR, original.getId());
	}
	
	@Test
	void addGastoDaIdsCrecientes() {
		Gasto primero = repositorio.addGasto(nuevo("10", "a"));
		Gasto segundo = repositorio.addGasto(nuevo("10", "a"));

		assertTrue(segundo.getId() > primero.getId());
	}

	@Test
	void addGastoQueYaTieneIdLanzaExcepcion() {
		Gasto guardado = repositorio.addGasto(nuevo("10", "pizza"));

		assertThrows(IllegalArgumentException.class, () -> repositorio.addGasto(guardado));
	}

	@Test
	void addGastoNullLanzaExcepcion() {
		assertThrows(NullPointerException.class, () -> repositorio.addGasto(null));
	}

	@Test
	void recuperaExactamenteLosMismosDatos() {
		Gasto guardado = repositorio.addGasto(
				new Gasto(new BigDecimal("1234567.89"), LocalDate.of(2026, 1, 5), comida, "  cena  "));

		Gasto leido = repositorio.findById(guardado.getId()).orElseThrow();

		assertEquals(new BigDecimal("1234567.89"), leido.getImporte());
		assertEquals(LocalDate.of(2026, 1, 5), leido.getFecha());
		assertEquals(comida, leido.getCategoria());
		assertEquals("cena", leido.getDescripcion());
	}

	@Test
	void guardaLaDescripcionVaciaComoVacia() {
		Gasto guardado = repositorio.addGasto(nuevo("3", null));

		assertEquals("", repositorio.findById(guardado.getId()).orElseThrow().getDescripcion());
	}

	@Test
	void findByIdInexistenteDevuelveVacio() {
		assertTrue(repositorio.findById(999).isEmpty());
	}

	@Test
	void getGastosDevuelveTodosLosGuardados() {
		assertTrue(repositorio.getGastos().isEmpty());

		repositorio.addGasto(nuevo("1", "a"));
		repositorio.addGasto(nuevo("2", "b"));

		assertEquals(2, repositorio.getGastos().size());
	}

	@Test
	void updateGastoCambiaLosDatos() {
		Gasto guardado = repositorio.addGasto(nuevo("10", "pizza"));
		Gasto modificado = new Gasto(guardado.getId(), new BigDecimal("12.50"), LocalDate.of(2027, 1, 2), comida, "pizza grande");

		assertTrue(repositorio.updateGasto(modificado));

		Gasto leido = repositorio.findById(guardado.getId()).orElseThrow();
		assertEquals(new BigDecimal("12.50"), leido.getImporte());
		assertEquals(LocalDate.of(2027, 1, 2), leido.getFecha());
		assertEquals("pizza grande", leido.getDescripcion());
		assertEquals(1, repositorio.getGastos().size());
	}

	@Test
	void updateGastoQueYaNoExisteDevuelveFalse() {
		Gasto fantasma = new Gasto(999, new BigDecimal("5"), HOY, comida, "");

		assertFalse(repositorio.updateGasto(fantasma));
	}

	@Test
	void updateGastoSinGuardarLanzaExcepcion() {
		assertThrows(IllegalArgumentException.class, () -> repositorio.updateGasto(nuevo("10", "pizza")));
	}

	@Test
	void removeGastoBorraElGastoYLaSegundaVezDevuelveFalse() {
		Gasto guardado = repositorio.addGasto(nuevo("10", "pizza"));

		assertTrue(repositorio.removeGasto(guardado.getId()));
		assertTrue(repositorio.findById(guardado.getId()).isEmpty());
		assertFalse(repositorio.removeGasto(guardado.getId()));
	}

	@Test
	void unIdBorradoNoSeReutiliza() {
		Gasto primero = repositorio.addGasto(nuevo("10", "a"));
		repositorio.removeGasto(primero.getId());

		Gasto segundo = repositorio.addGasto(nuevo("10", "b"));

		assertTrue(segundo.getId() > primero.getId());
	}
}
