package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tds.gastos.adapters.repository.CuentaRepository;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.Persona;
import tds.gastos.negocio.modelo.RepartoEquitativo;
import tds.gastos.negocio.modelo.RepartoPorPorcentajes;

/** Lo que tiene que cumplir cualquier repositorio de cuentas. Se ejecuta con el de memoria y con el de SQLite. */
abstract class CuentaRepositoryTest {

    protected static final LocalDate HOY = LocalDate.of(2026, 12, 28);

    protected final Categoria comida = new Categoria("Alimentación");
    protected final Persona raquel = new Persona("Raquel");
    protected final Persona luis = new Persona("Luis");
    protected final Persona maria = new Persona("María");

    protected CuentaRepository repositorio;

    protected abstract CuentaRepository crearRepositorio();

    @BeforeEach
    void preparar() {
        repositorio = crearRepositorio();
    }

    protected CuentaCompartida equitativa(String nombre) {
        return new CuentaCompartida(nombre, List.of(raquel, luis, maria), new RepartoEquitativo());
    }

    protected GastoCompartido gasto(String importe, Persona pagador) {
        return new GastoCompartido(new BigDecimal(importe), HOY, comida, "cena", pagador);
    }

    @Test
    void laCuentaSeGuardaConIdYConservaElOrdenDeLasPersonas() {
        CuentaCompartida guardada = repositorio.addCuenta(equitativa("Piso"));

        assertTrue(guardada.getId() > 0);
        CuentaCompartida leida = repositorio.findById(guardada.getId()).orElseThrow();
        assertEquals("Piso", leida.getNombre());
        assertEquals(List.of(raquel, luis, maria), leida.getPersonas());
        assertTrue(leida.getGastos().isEmpty());
    }

    @Test
    void losPorcentajesSeConservan() {
        Map<Persona, BigDecimal> porcentajes = Map.of(raquel, new BigDecimal("40"), luis, new BigDecimal("30"),
                maria, new BigDecimal("30"));
        CuentaCompartida guardada = repositorio.addCuenta(new CuentaCompartida("Viaje",
                List.of(raquel, luis, maria), new RepartoPorPorcentajes(porcentajes)));
        repositorio.addGasto(guardada.getId(), gasto("30", raquel));

        CuentaCompartida leida = repositorio.findByNombre("viaje").orElseThrow();
        assertEquals(new BigDecimal("18.00"), leida.getSaldo(raquel));
        assertEquals(new BigDecimal("-9.00"), leida.getSaldo(luis));
    }

    @Test
    void cadaGastoVaASuCuenta() {
        long piso = repositorio.addCuenta(equitativa("Piso")).getId();
        long viaje = repositorio.addCuenta(equitativa("Viaje")).getId();

        GastoCompartido guardado = repositorio.addGasto(piso, gasto("30", raquel));

        assertTrue(guardado.getId() > 0);
        assertEquals(List.of(guardado), repositorio.findById(piso).orElseThrow().getGastos());
        assertEquals(raquel, repositorio.findById(piso).orElseThrow().getGastos().get(0).getPagador());
        assertTrue(repositorio.findById(viaje).orElseThrow().getGastos().isEmpty());
    }

    @Test
    void modificarYBorrarUnGastoCambiaLosSaldos() {
        long piso = repositorio.addCuenta(equitativa("Piso")).getId();
        GastoCompartido guardado = repositorio.addGasto(piso, gasto("30", raquel));

        assertTrue(repositorio.updateGasto(gasto("9", luis).conId(guardado.getId())));
        assertEquals(new BigDecimal("6.00"), repositorio.findById(piso).orElseThrow().getSaldo(luis));

        assertTrue(repositorio.removeGasto(guardado.getId()));
        assertFalse(repositorio.removeGasto(guardado.getId()), "ya no existe");
        assertEquals(new BigDecimal("0.00"), repositorio.findById(piso).orElseThrow().getSaldo(luis));
    }

    @Test
    void modificarUnGastoQueNoExisteDevuelveFalse() {
        assertFalse(repositorio.updateGasto(gasto("9", luis).conId(99)));
    }
}
