package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/*
 *  Pruebas de Gasto: los datos inválidos fallan al crearlo (HU-01, criterio 2), el importe lleva siempre
 *  dos decimales y la igualdad se decide por el id.
 */
class GastoTest {

	private static final LocalDate HOY = LocalDate.of(2026, 12, 24);

	private final Categoria comida = new Categoria("Comida");

	private Gasto gasto(String importe) {
		return new Gasto(new BigDecimal(importe), HOY, comida, "pizza");
	}

	/* Comprueba que lanza DatoInvalidoException y que señala el campo esperado */
	private static void assertCampo(String campo, Executable accion) {
		DatoInvalidoException error = assertThrows(DatoInvalidoException.class, accion);
		assertEquals(campo, error.getCampo());
	}

	@Test
	void unImporteCeroNegativoONuloSenalaElImporte() {
		assertCampo("importe", () -> gasto("0"));
		assertCampo("importe", () -> gasto("-5"));
		assertCampo("importe", () -> new Gasto(null, HOY, comida, ""));
	}

	@Test
	void unImporteQueSeRedondeaACeroTampocoEsValido() {
		assertCampo("importe", () -> gasto("0.004"));
	}

	@Test
	void laFechaEsObligatoria() {
		assertCampo("fecha", () -> new Gasto(new BigDecimal("5"), null, comida, ""));
	}

	@Test
	void laCategoriaEsObligatoria() {
		assertCampo("categoría", () -> new Gasto(new BigDecimal("5"), HOY, null, ""));
	}

	@Test
	void elImporteSeGuardaConDosDecimales() {
		assertEquals(new BigDecimal("10.00"), gasto("10").getImporte());
		assertEquals(new BigDecimal("10.01"), gasto("10.005").getImporte());
	}

	@Test
	void laDescripcionEsOpcionalYSeLimpia() {
		assertEquals("", new Gasto(new BigDecimal("5"), HOY, comida, null).getDescripcion());
		assertEquals("cena", new Gasto(new BigDecimal("5"), HOY, comida, "  cena  ").getDescripcion());
	}

	@Test
	void unGastoNuevoNoTieneId() {
		assertEquals(Gasto.SIN_GUARDAR, gasto("5").getId());
	}

	@Test
	void unIdNegativoNoEsValido() {
		assertThrows(IllegalArgumentException.class, () -> new Gasto(-1, new BigDecimal("5"), HOY, comida, ""));
	}

	@Test
	void conIdDevuelveOtroGastoConLosMismosDatosYElOriginalNoCambia() {
		Gasto original = gasto("10");

		Gasto guardado = original.conId(7);

		assertEquals(7L, guardado.getId());
		assertEquals(Gasto.SIN_GUARDAR, original.getId());
		assertEquals(original.getImporte(), guardado.getImporte());
		assertEquals(original.getFecha(), guardado.getFecha());
		assertEquals(original.getCategoria(), guardado.getCategoria());
		assertEquals(original.getDescripcion(), guardado.getDescripcion());
	}

	@Test
	void dosGastosGuardadosConElMismoIdSonIgualesAunqueCambienLosDatos() {
		Gasto antes = gasto("10").conId(3);
		Gasto despues = new Gasto(3, new BigDecimal("99"), HOY, comida, "otra cosa");

		assertEquals(antes, despues);
		assertEquals(antes.hashCode(), despues.hashCode());
	}

	@Test
	void dosGastosConDistintoIdNoSonIguales() {
		assertFalse(gasto("10").conId(1).equals(gasto("10").conId(2)));
	}

	@Test
	void unGastoSinGuardarSoloEsIgualASiMismo() {
		Gasto a = gasto("10");
		Gasto b = gasto("10");

		assertTrue(a.equals(a));
		assertFalse(a.equals(b));
	}
}
