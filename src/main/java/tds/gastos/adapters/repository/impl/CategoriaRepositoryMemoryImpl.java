package tds.gastos.adapters.repository.impl;

import static com.google.common.base.Preconditions.checkNotNull;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import tds.gastos.adapters.repository.CategoriaRepository;
import tds.gastos.negocio.modelo.Categoria;

/*
 *  Implementación de CategoriaRepository en memoria.
 */
public class CategoriaRepositoryMemoryImpl implements CategoriaRepository {
	
	private final Set<Categoria> categorias = new LinkedHashSet<>();
	
	@Override
	public boolean addCategoria(Categoria categoria) {
		checkNotNull(categoria, "categoria");
		return categorias.add(categoria);
	}
	
	@Override
	public List<Categoria> getCategorias() {
		return List.copyOf(categorias);
	}
}
