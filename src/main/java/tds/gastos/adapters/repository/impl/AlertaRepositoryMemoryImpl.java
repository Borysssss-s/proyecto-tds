package tds.gastos.adapters.repository.impl;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import tds.gastos.adapters.repository.AlertaRepository;
import tds.gastos.negocio.modelo.Alerta;

/** Alertas en memoria, para probar sin base de datos. */
public class AlertaRepositoryMemoryImpl implements AlertaRepository {

    private final Map<Long, Alerta> alertas = new TreeMap<>();
    private long ultimoId = 0;

    @Override
    public void addAlerta(Alerta alerta) {
        alerta.setId(++ultimoId);
        alertas.put(alerta.getId(), alerta);
    }

    @Override
    public boolean removeAlerta(long id) {
        return alertas.remove(id) != null;
    }

    @Override
    public List<Alerta> getAlertas() {
        return List.copyOf(alertas.values());
    }
}
