package tds.gastos;

import tds.gastos.adapters.repository.impl.AlertaRepositoryMemoryImpl;
import tds.gastos.adapters.repository.impl.CategoriaRepositoryMemoryImpl;
import tds.gastos.adapters.repository.impl.CuentaRepositoryMemoryImpl;
import tds.gastos.adapters.repository.impl.GastoRepositoryMemoryImpl;
import tds.gastos.adapters.repository.impl.NotificacionRepositoryMemoryImpl;

/**
 * Configuración sin base de datos, para probar la interfaz. Los datos se pierden al cerrar.
 * Tampoco hay transacciones: si una importación falla a medias, no se deshace.
 */
public class ConfiguracionMemoriaImpl extends Configuracion {

    public ConfiguracionMemoriaImpl() {
        super(new GastoRepositoryMemoryImpl(), new CategoriaRepositoryMemoryImpl(), new AlertaRepositoryMemoryImpl(),
                new NotificacionRepositoryMemoryImpl(), new CuentaRepositoryMemoryImpl(), Runnable::run);
    }
}
