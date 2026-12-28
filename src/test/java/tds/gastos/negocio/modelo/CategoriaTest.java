package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/*
 *  Pruebas de Categoria: la igualdad sin distinguir mayúsculas (HU-04, criterio 2), el nombre inválido
 *  y las categorías predefinidas (HU-05).
 */
class CategoriaTest {

	@Test
	void dosCategoriasConElMismoNombreSinDistinguirMayusculasSonIguales() {
		Categoria a = new Categoria("Comida");
		Categoria b = new Categoria("cOMIDA");

		assertEquals(a, b);
		assertEquals(a.hashCode(), b.hashCode());
	}

	@Test
	void laIgualdadIgnoraMayusculasTambienConLetrasNoAscii() {
		assertEquals(new Categoria("Ñandú"), new Categoria("ñANDÚ"));
	}

	@Test
	void lasTildesCuentanComoLetrasDistintas() {
		assertFalse(new Categoria("Alimentación").equals(new Categoria("Alimentacion")));
	}

	@Test
	void serPredefinidaNoInfluyeEnLaIgualdad() {
		Categoria predefinida = new Categoria("Otros", true);
		Categoria delUsuario = new Categoria("otros", false);

		assertEquals(predefinida, delUsuario);
		assertEquals(predefinida.hashCode(), delUsuario.hashCode());
	}

	@Test
	void laClaveEsElNombreEnMinusculas() {
		assertEquals("ñandú", new Categoria("ÑANDÚ").getClave());
	}

	@Test
	void unNombreNuloLanzaDatoInvalidoSenalandoLaCategoria() {
		DatoInvalidoException error = assertThrows(DatoInvalidoException.class, () -> new Categoria(null));

		assertEquals("categoría", error.getCampo());
	}

	@Test
	void unNombreVacioOEnBlancoLanzaDatoInvalido() {
		assertThrows(DatoInvalidoException.class, () -> new Categoria(""));
		assertThrows(DatoInvalidoException.class, () -> new Categoria("   "));
	}

	@Test
	void elNombreSeGuardaSinEspaciosEnLosBordes() {
		assertEquals("Comida", new Categoria("  Comida ").getNombre());
	}

	@Test
	void unaCategoriaDelUsuarioNoEsPredefinida() {
		assertFalse(new Categoria("Gimnasio").isPredefinida());
	}

	@Test
	void lasPredefinidasEstanMarcadasComoTalesEIncluyenLasDelEnunciado() {
		List<Categoria> predefinidas = Categoria.getPredefinidas();

		assertTrue(predefinidas.stream().allMatch(Categoria::isPredefinida));
		assertTrue(predefinidas.contains(new Categoria("alimentación")));
		assertTrue(predefinidas.contains(new Categoria("transporte")));
		assertTrue(predefinidas.contains(new Categoria("entretenimiento")));
	}

	@Test
	void lasPredefinidasNoTienenNombresRepetidos() {
		List<Categoria> predefinidas = Categoria.getPredefinidas();

		assertEquals((long) predefinidas.size(), predefinidas.stream().map(Categoria::getClave).distinct().count());
	}
}
