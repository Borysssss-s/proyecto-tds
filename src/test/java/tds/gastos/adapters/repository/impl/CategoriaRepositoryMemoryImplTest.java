package tds.gastos.adapters.repository.impl;

import tds.gastos.adapters.repository.CategoriaRepository;

class CategoriaRepositoryMemoryImplTest extends CategoriaRepositoryTest {
	
	@Override
	protected CategoriaRepository crearRepositorio() {
		return new CategoriaRepositoryMemoryImpl();
	}
}
