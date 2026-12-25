package tds.gastos.adapters.repository;

import java.util.List;
import java.util.Optional;

import tds.gastos.negocio.modelo.Gasto;

/*
 *  Repositorio de gastos: encapsula cómo se guardan y se recuperan los gastos y se usa 
 *  como si fuera una colección.
 *  Los fallos de almacenamiento se notifican con ErrorPersistenciaException.
 */
public interface GastoRepository {
	
	/* Guarda un gasto nuevo. */
	Gasto addGasto(Gasto gasto);
	
	/* Sustituye el gasto guardado que tiene el mismo id. */
	boolean updateGasto(Gasto gasto);
	
	/* Borra el gasto con ese id. Devuelve true si existía y false si ya no existía. */
	boolean removeGasto(long id);
	
	Optional<Gasto> findById(long id);
	
	/* Todos los gastos, sin orden garantizado: el orden lo decide quien los va a mostrar. */
	List<Gasto> getGastos();
}
