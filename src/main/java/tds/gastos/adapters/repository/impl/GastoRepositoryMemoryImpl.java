package tds.gastos.adapters.repository.impl;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import tds.gastos.adapters.repository.GastoRepository;
import tds.gastos.negocio.modelo.Gasto;

/*
 *  Implementación de GastoRepository en memoria.
 */
public class GastoRepositoryMemoryImpl implements GastoRepository {
	
	/* Ordenado por id, que es el orden de registro. El id sale de un contador que nunca retrocede. */
	private final Map<Long, Gasto> gastos = new TreeMap<>();
	
	private long ultimoId = 0;
	
	@Override
	public Gasto addGasto(Gasto gasto) {
		checkNotNull(gasto, "gasto");
		checkArgument(gasto.getId() == Gasto.SIN_GUARDAR, "El gasto ya está guardado (id %s)", gasto.getId());
		
		Gasto guardado = gasto.conId(++ultimoId);
		gastos.put(guardado.getId(), guardado);
		return guardado;
	}
	
	@Override
	public boolean updateGasto(Gasto gasto) {
		checkNotNull(gasto, "gasto");
		checkArgument(gasto.getId() != Gasto.SIN_GUARDAR, "No se puede actualizar un gasto que no se ha guardado");
		
		if (!gastos.containsKey(gasto.getId())) {
			return false;
		}
		
		gastos.put(gasto.getId(), gasto);
		return true;
	}
	
	@Override
	public boolean removeGasto(long id) {
		return gastos.remove(id) != null;
	}
	
	@Override
	public Optional<Gasto> findById(long id) {
		return Optional.ofNullable(gastos.get(id));
	}
	
	@Override
	public List<Gasto> getGastos() {
		return List.copyOf(gastos.values());
	}
}
