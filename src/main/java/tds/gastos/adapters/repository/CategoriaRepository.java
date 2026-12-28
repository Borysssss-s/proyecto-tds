package tds.gastos.adapters.repository;

import java.util.List;

import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.DatoInvalidoException;

/*
 *  Repositorio de categorías.
 */
public interface CategoriaRepository {
	
	/*  Guarda la categoría
	 *  Se comprueba y se guarda en una sola operación para que dos procesos no puedan crear la misma
	 *  categoría a la vez.
	 */
	boolean addCategoria(Categoria categoria);
	
	/* Todas las categorías, en el orden en que se agregaron. */
	List<Categoria> getCategorias();
	
	/* Lanza DatoInvalidoException si la categoría no está guardada. */
	default void comprobarQueExiste(Categoria categoria) {
		if (!getCategorias().contains(categoria)) {
			throw new DatoInvalidoException("categoría", "La categoría \"" + categoria + "\" no existe");
		}
	}
}
