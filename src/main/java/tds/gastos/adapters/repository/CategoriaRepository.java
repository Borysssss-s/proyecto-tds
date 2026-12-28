package tds.gastos.adapters.repository;

import java.util.List;

import tds.gastos.negocio.modelo.Categoria;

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
}
