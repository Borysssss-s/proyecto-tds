package tds.gastos;

import tds.gastos.adapters.repository.impl.AlertaRepositoryMemoryImpl;
import tds.gastos.adapters.repository.impl.CategoriaRepositoryMemoryImpl;
import tds.gastos.adapters.repository.impl.GastoRepositoryMemoryImpl;
import tds.gastos.adapters.repository.impl.NotificacionRepositoryMemoryImpl;
import tds.gastos.negocio.controladores.ControladorGastos;

/* Configuración sin base de datos, para probar la interfaz. Los datos se pierden al cerrar. */
public class ConfiguracionMemoriaImpl extends Configuracion {

	private final ControladorGastos controlador;
	
	public ConfiguracionMemoriaImpl() {
		this.controlador = new ControladorGastos(new GastoRepositoryMemoryImpl(), 
												 new CategoriaRepositoryMemoryImpl(),
												 new AlertaRepositoryMemoryImpl(),
												 new NotificacionRepositoryMemoryImpl());
	}
	
	@Override
	public ControladorGastos getControladorGastos() {
		return controlador;
	}
}
