package tds.gastos.adapters.repository.impl;

import tds.gastos.adapters.repository.CuentaRepository;

class CuentaRepositoryMemoryImplTest extends CuentaRepositoryTest {

    @Override
    protected CuentaRepository crearRepositorio() {
        return new CuentaRepositoryMemoryImpl();
    }
}
