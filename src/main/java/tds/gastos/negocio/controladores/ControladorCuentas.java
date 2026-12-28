package tds.gastos.negocio.controladores;

import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import tds.gastos.adapters.repository.CategoriaRepository;
import tds.gastos.adapters.repository.CuentaRepository;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.Persona;
import tds.gastos.negocio.modelo.PoliticaReparto;

/** Controlador de las cuentas compartidas y sus gastos (HU-19 a HU-22). */
public class ControladorCuentas {

    private final CuentaRepository repositorioCuentas;
    private final CategoriaRepository repositorioCategorias;

    public ControladorCuentas(CuentaRepository repositorioCuentas, CategoriaRepository repositorioCategorias) {
        this.repositorioCuentas = checkNotNull(repositorioCuentas);
        this.repositorioCategorias = checkNotNull(repositorioCategorias);
    }

    /**
     * Crea y guarda una cuenta (HU-19 y HU-20). Todos los saldos empiezan a 0.
     *
     * @throws DatoInvalidoException si algún dato no es válido o ya hay una cuenta con ese nombre
     */
    public CuentaCompartida crearCuenta(String nombre, List<Persona> personas, PoliticaReparto reparto) {
        CuentaCompartida cuenta = new CuentaCompartida(nombre, personas, reparto);
        if (repositorioCuentas.findByNombre(cuenta.getNombre()).isPresent()) {
            throw new DatoInvalidoException("nombre", "Ya existe una cuenta llamada \"" + cuenta + "\"");
        }
        return repositorioCuentas.addCuenta(cuenta);
    }

    public List<CuentaCompartida> getCuentas() {
        return repositorioCuentas.getCuentas();
    }

    public Optional<CuentaCompartida> buscarCuenta(String nombre) {
        return repositorioCuentas.findByNombre(nombre);
    }

    /**
     * Registra un gasto en la cuenta (HU-21).
     *
     * @throws DatoInvalidoException si algún dato no es válido o el pagador no es de la cuenta
     */
    public GastoCompartido registrarGasto(long idCuenta, BigDecimal importe, LocalDate fecha, Categoria categoria,
            String descripcion, Persona pagador) {
        GastoCompartido gasto = new GastoCompartido(importe, fecha, categoria, descripcion, pagador);
        comprobar(idCuenta, gasto);
        return repositorioCuentas.addGasto(idCuenta, gasto);
    }

    /** @throws DatoInvalidoException como en registrarGasto, y también si el gasto ya no existe */
    public GastoCompartido modificarGasto(long idCuenta, long idGasto, BigDecimal importe, LocalDate fecha,
            Categoria categoria, String descripcion, Persona pagador) {
        GastoCompartido gasto = new GastoCompartido(idGasto, importe, fecha, categoria, descripcion, pagador);
        comprobar(idCuenta, gasto);
        if (!repositorioCuentas.updateGasto(gasto)) {
            throw new DatoInvalidoException("gasto", "El gasto ya no existe");
        }
        return gasto;
    }

    /** @throws DatoInvalidoException si el gasto ya no existe */
    public void borrarGasto(long idGasto) {
        if (!repositorioCuentas.removeGasto(idGasto)) {
            throw new DatoInvalidoException("gasto", "El gasto ya no existe");
        }
    }

    private void comprobar(long idCuenta, GastoCompartido gasto) {
        repositorioCategorias.comprobarQueExiste(gasto.getCategoria());
        repositorioCuentas.findById(idCuenta)
                .orElseThrow(() -> new DatoInvalidoException("cuenta", "La cuenta ya no existe"))
                .comprobarPagador(gasto);
    }
}
