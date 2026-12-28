package tds.gastos.negocio.controladores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import tds.gastos.Configuracion;
import tds.gastos.ConfiguracionMemoriaImpl;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.PeriodoMensual;
import tds.gastos.negocio.modelo.Persona;
import tds.gastos.negocio.modelo.RepartoEquitativo;

/** HU-19 a HU-22, con repositorios en memoria. */
class ControladorCuentasTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 28);

    private final Persona raquel = new Persona("Raquel");
    private final Persona luis = new Persona("Luis");
    private final Persona maria = new Persona("María");
    private final Categoria comida = new Categoria("Alimentación");

    private final Configuracion configuracion = new ConfiguracionMemoriaImpl();
    private final ControladorCuentas controlador = configuracion.getControladorCuentas();

    private CuentaCompartida crear(String nombre) {
        return controlador.crearCuenta(nombre, List.of(raquel, luis, maria), new RepartoEquitativo());
    }

    private GastoCompartido registrar(CuentaCompartida cuenta, String importe, Persona pagador) {
        return controlador.registrarGasto(cuenta.getId(), new BigDecimal(importe), HOY, comida, "", pagador);
    }

    private Map<Persona, BigDecimal> saldos() {
        return controlador.getCuentas().get(0).getSaldos();
    }

    private static void assertCampo(String campo, Executable accion) {
        assertEquals(campo, assertThrows(DatoInvalidoException.class, accion).getCampo());
    }

    @Test
    void ejemploDelEnunciado() {
        CuentaCompartida cuenta = crear("Piso");
        saldos().values().forEach(s -> assertEquals(new BigDecimal("0.00"), s));

        registrar(cuenta, "30", raquel);

        assertEquals(new BigDecimal("20.00"), saldos().get(raquel));
        assertEquals(new BigDecimal("-10.00"), saldos().get(luis));
        assertEquals(new BigDecimal("-10.00"), saldos().get(maria));
    }

    @Test
    void noPuedeHaberDosCuentasConElMismoNombre() {
        crear("Piso");
        assertCampo("nombre", () -> crear(" piso "));
        assertEquals(1, controlador.getCuentas().size());
    }

    @Test
    void unPagadorDeFueraDeLaCuentaNoSeGuarda() {
        CuentaCompartida cuenta = crear("Piso");
        assertCampo("pagador", () -> registrar(cuenta, "30", new Persona("Ana")));
        assertCampo("pagador", () -> registrar(cuenta, "30", null));
        assertTrue(controlador.getCuentas().get(0).getGastos().isEmpty());
    }

    @Test
    void losDatosDelGastoSeCompruebanComoEnUnoPersonal() {
        CuentaCompartida cuenta = crear("Piso");
        assertCampo("importe", () -> registrar(cuenta, "-3", raquel));
        assertCampo("categoría", () -> controlador.registrarGasto(cuenta.getId(), BigDecimal.TEN, HOY,
                new Categoria("Inventada"), "", raquel));
    }

    @Test
    void modificarYBorrarRecalculanLosSaldos() {
        CuentaCompartida cuenta = crear("Piso");
        GastoCompartido gasto = registrar(cuenta, "30", raquel);

        controlador.modificarGasto(cuenta.getId(), gasto.getId(), new BigDecimal("9"), HOY, comida, "", luis);
        assertEquals(new BigDecimal("6.00"), saldos().get(luis));

        controlador.borrarGasto(gasto.getId());
        assertEquals(new BigDecimal("0.00"), saldos().get(luis));
        assertCampo("gasto", () -> controlador.borrarGasto(gasto.getId()));
    }

    /** Decisión de diseño: las cuentas compartidas no cuentan en la consulta ni en las alertas personales. */
    @Test
    void losGastosCompartidosNoCuentanComoPersonales() {
        configuracion.getControladorAlertas().crearAlerta(BigDecimal.TEN, new PeriodoMensual(), null);

        registrar(crear("Piso"), "300", raquel);

        assertTrue(configuracion.getControladorGastos().getGastos().isEmpty());
        assertTrue(configuracion.getControladorAlertas().getNotificaciones().isEmpty());
    }
}
