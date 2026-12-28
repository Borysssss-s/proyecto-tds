package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class CuentaCompartidaTest {

    private final Persona raquel = new Persona("Raquel");
    private final Persona luis = new Persona("Luis");
    private final Persona maria = new Persona("María");
    private final Categoria comida = new Categoria("Comida");

    private GastoCompartido gasto(String importe, Persona pagador) {
        return new GastoCompartido(new BigDecimal(importe), LocalDate.of(2026, 12, 1), comida, "", pagador);
    }

    private static CuentaCompartida equitativa(Persona... personas) {
        return new CuentaCompartida("Piso", List.of(personas), new RepartoEquitativo());
    }

    private static BigDecimal euros(String cantidad) {
        return new BigDecimal(cantidad).setScale(2);
    }

    @Test
    void ejemploDelEnunciadoConRepartoEquitativo() {
        CuentaCompartida cuenta = equitativa(raquel, luis, maria);

        cuenta.registrarGasto(gasto("30", raquel));
        assertEquals(euros("20"), cuenta.getSaldo(raquel));
        assertEquals(euros("-10"), cuenta.getSaldo(luis));
        assertEquals(euros("-10"), cuenta.getSaldo(maria));

        // El enunciado dice que Luis queda en -7, pero entonces los saldos sumarían -3.
        // Luis ha pagado 9 y debe 10 + 3 = 13, así que su saldo es -4 (17 - 4 - 13 = 0).
        cuenta.registrarGasto(gasto("9", luis));
        assertEquals(euros("17"), cuenta.getSaldo(raquel));
        assertEquals(euros("-4"), cuenta.getSaldo(luis));
        assertEquals(euros("-13"), cuenta.getSaldo(maria));
    }

    @Test
    void ejemploDelEnunciadoConPorcentajes() {
        Map<Persona, BigDecimal> porcentajes = new LinkedHashMap<>();
        porcentajes.put(raquel, new BigDecimal("40"));
        porcentajes.put(luis, new BigDecimal("30"));
        porcentajes.put(maria, new BigDecimal("30"));
        CuentaCompartida cuenta = new CuentaCompartida("Viaje",
                List.of(raquel, luis, maria), new RepartoPorPorcentajes(porcentajes));

        cuenta.registrarGasto(gasto("30", raquel));

        assertEquals(euros("18"), cuenta.getSaldo(raquel));
        assertEquals(euros("-9"), cuenta.getSaldo(luis));
        assertEquals(euros("-9"), cuenta.getSaldo(maria));
        assertEquals(List.of(raquel, luis, maria), cuenta.getPersonas());
    }

    @Test
    void alPrincipioTodosLosSaldosSonCero() {
        CuentaCompartida cuenta = equitativa(raquel, luis);
        cuenta.getSaldos().values().forEach(s -> assertEquals(euros("0"), s));
    }

    /** 10 € entre tres no es exacto: un céntimo va a una persona y los saldos siguen sumando 0 (HU-22). */
    @Test
    void losSaldosSumanSiempreCeroAunqueElRepartoNoSeaExacto() {
        CuentaCompartida cuenta = equitativa(raquel, luis, maria);
        cuenta.registrarGasto(gasto("10", raquel));
        assertEquals(euros("6.66"), cuenta.getSaldo(raquel));
        assertEquals(euros("-3.33"), cuenta.getSaldo(luis));

        cuenta.registrarGasto(gasto("0.01", luis));
        cuenta.registrarGasto(gasto("7.55", maria));

        assertEquals(euros("0"), suma(cuenta));
    }

    @Test
    void losSaldosSumanCeroTambienConPorcentajesConDecimales() {
        CuentaCompartida cuenta = new CuentaCompartida("Viaje", List.of(raquel, luis, maria),
                new RepartoPorPorcentajes(Map.of(raquel, new BigDecimal("33.34"), luis, new BigDecimal("33.33"),
                        maria, new BigDecimal("33.33"))));
        cuenta.registrarGasto(gasto("0.05", raquel));
        cuenta.registrarGasto(gasto("99.99", luis));

        assertEquals(euros("0"), suma(cuenta));
    }

    private static BigDecimal suma(CuentaCompartida cuenta) {
        return cuenta.getSaldos().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void porcentajesQueNoSumanCienSeRechazan() {
        Map<Persona, BigDecimal> mal = Map.of(raquel, new BigDecimal("50"), luis, new BigDecimal("40"));
        assertThrows(DatoInvalidoException.class, () -> new RepartoPorPorcentajes(mal));
    }

    @Test
    void porcentajesDePersonasQueNoSonDeLaCuentaSeRechazan() {
        PoliticaReparto reparto = new RepartoPorPorcentajes(
                Map.of(raquel, new BigDecimal("50"), luis, new BigDecimal("50")));
        assertThrows(DatoInvalidoException.class,
                () -> new CuentaCompartida("Mal", List.of(raquel, maria), reparto));
    }

    @Test
    void hacenFaltaAlMenosDosPersonasSinRepetir() {
        assertThrows(DatoInvalidoException.class,
                () -> equitativa(raquel));
        assertThrows(DatoInvalidoException.class,
                () -> equitativa(raquel, new Persona("Raquel")));
    }

    @Test
    void laListaDePersonasNoSePuedeModificar() {
        CuentaCompartida cuenta = equitativa(raquel, luis);
        assertThrows(UnsupportedOperationException.class, () -> cuenta.getPersonas().add(maria));
    }

    @Test
    void unPagadorDeFueraDeLaCuentaSeRechaza() {
        CuentaCompartida cuenta = equitativa(raquel, luis);
        assertThrows(DatoInvalidoException.class, () -> cuenta.registrarGasto(gasto("5", maria)));
    }
}
