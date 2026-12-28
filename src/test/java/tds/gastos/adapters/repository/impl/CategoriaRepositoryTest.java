package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tds.gastos.adapters.repository.CategoriaRepository;
import tds.gastos.negocio.modelo.Categoria;

/* Pruebas del contrato de CategoriaRepository. Las ejecuta cada implementación. */
abstract class CategoriaRepositoryTest {
	
	protected CategoriaRepository repositorio;
	
	/* Cada implementación crea un repositorio vacío. */
	protected abstract CategoriaRepository crearRepositorio();
	
	@BeforeEach
	void preparar() {
		repositorio = crearRepositorio();
	}

	@Test
	void unRepositorioNuevoNoTieneCategorias() {
		assertTrue(repositorio.getCategorias().isEmpty());
	}

	@Test
	void agregaYDevuelveEnElOrdenEnQueSeAgregaron() {
		assertTrue(repositorio.addCategoria(new Categoria("Comida")));
		assertTrue(repositorio.addCategoria(new Categoria("Videojuegos")));
		assertTrue(repositorio.addCategoria(new Categoria("Alquiler")));

		assertEquals(List.of(new Categoria("Comida"), new Categoria("Videojuegos"), new Categoria("Alquiler")),
				repositorio.getCategorias());
	}

	@Test
	void noAgregaUnaCategoriaRepetidaIgnorandoMayusculas() {
		assertTrue(repositorio.addCategoria(new Categoria("Comida")));

		assertFalse(repositorio.addCategoria(new Categoria("comida")));
		assertFalse(repositorio.addCategoria(new Categoria("COMIDA")));
		assertEquals(1, repositorio.getCategorias().size());
	}

	@Test
	void ignoraMayusculasTambienConLetrasNoAscii() {
		assertTrue(repositorio.addCategoria(new Categoria("Ñandú")));

		assertFalse(repositorio.addCategoria(new Categoria("ñandú")));
		assertEquals(1, repositorio.getCategorias().size());
	}

	@Test
	void lasTildesCuentanComoLetrasDistintas() {
		assertTrue(repositorio.addCategoria(new Categoria("Alimentación")));

		assertTrue(repositorio.addCategoria(new Categoria("Alimentacion")));
		assertEquals(2, repositorio.getCategorias().size());
	}

	@Test
	void cargarLasPredefinidasVariasVecesNoDuplicaNada() {
		Categoria.getPredefinidas().forEach(repositorio::addCategoria);
		Categoria.getPredefinidas().forEach(repositorio::addCategoria);

		List<Categoria> guardadas = repositorio.getCategorias();
		assertEquals(Categoria.getPredefinidas().size(), guardadas.size());
		assertTrue(guardadas.stream().allMatch(Categoria::isPredefinida));
	}

	@Test
	void conservaSiEsPredefinidaOCreadaPorElUsuario() {
		repositorio.addCategoria(new Categoria("Otros", true));
		repositorio.addCategoria(new Categoria("Gimnasio"));

		List<Categoria> guardadas = repositorio.getCategorias();
		assertTrue(guardadas.get(0).isPredefinida());
		assertFalse(guardadas.get(1).isPredefinida());
	}

	@Test
	void addCategoriaNullLanzaExcepcion() {
		assertThrows(NullPointerException.class, () -> repositorio.addCategoria(null));
	}
}
