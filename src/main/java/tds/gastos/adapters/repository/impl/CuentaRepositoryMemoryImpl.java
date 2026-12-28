package tds.gastos.adapters.repository.impl;

import static com.google.common.base.Preconditions.checkArgument;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import tds.gastos.adapters.repository.CuentaRepository;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.GastoCompartido;

/** Cuentas compartidas en memoria, para probar sin base de datos. */
public class CuentaRepositoryMemoryImpl implements CuentaRepository {

    /** Un gasto y la cuenta a la que pertenece, como una fila de la tabla. */
    private record Fila(long idCuenta, GastoCompartido gasto) {
    }

    private final Map<Long, CuentaCompartida> cuentas = new TreeMap<>();
    private final Map<Long, Fila> gastos = new TreeMap<>();
    private long ultimaCuenta = 0;
    private long ultimoGasto = 0;

    @Override
    public CuentaCompartida addCuenta(CuentaCompartida cuenta) {
        checkArgument(findByNombre(cuenta.getNombre()).isEmpty(), "Ya existe la cuenta %s", cuenta);
        CuentaCompartida guardada = cuenta.conId(++ultimaCuenta);
        cuentas.put(guardada.getId(), guardada);
        return guardada;
    }

    @Override
    public List<CuentaCompartida> getCuentas() {
        return cuentas.values().stream().map(this::conSusGastos).toList();
    }

    @Override
    public GastoCompartido addGasto(long idCuenta, GastoCompartido gasto) {
        checkArgument(cuentas.containsKey(idCuenta), "No existe la cuenta %s", idCuenta);
        checkArgument(gasto.getId() == Gasto.SIN_GUARDAR, "El gasto ya está guardado (id %s)", gasto.getId());
        GastoCompartido guardado = gasto.conId(++ultimoGasto);
        gastos.put(guardado.getId(), new Fila(idCuenta, guardado));
        return guardado;
    }

    @Override
    public boolean updateGasto(GastoCompartido gasto) {
        return gastos.computeIfPresent(gasto.getId(), (id, fila) -> new Fila(fila.idCuenta(), gasto)) != null;
    }

    @Override
    public boolean removeGasto(long idGasto) {
        return gastos.remove(idGasto) != null;
    }

    private CuentaCompartida conSusGastos(CuentaCompartida cuenta) {
        CuentaCompartida copia = cuenta.conId(cuenta.getId());
        gastos.values().stream()
                .filter(fila -> fila.idCuenta() == cuenta.getId())
                .map(Fila::gasto)
                .forEach(copia::registrarGasto);
        return copia;
    }
}
