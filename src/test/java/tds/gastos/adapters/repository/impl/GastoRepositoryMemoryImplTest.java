package tds.gastos.adapters.repository.impl;

import tds.gastos.adapters.repository.GastoRepository;

class GastoRepositoryMemoryImplTest extends GastoRepositoryTest {

	@Override
	protected GastoRepository crearRepositorio() {
		return new GastoRepositoryMemoryImpl();
	}
}
