package tds.gastos.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

class FiltroYResumenTest {

    private final Categoria transporte = Categoria.crear("Transporte");
    private final Categoria ocio = Categoria.crear("Ocio");

    private final Gasto busJulio = new Gasto(new BigDecimal("1.50"), LocalDate.of(2026, 7, 3), transporte, "bus");
    private final Gasto trenAgosto = new Gasto(new BigDecimal("20"), LocalDate.of(2026, 8, 15), transporte, "tren");
    private final Gasto cineAgosto = new Gasto(new BigDecimal("8"), LocalDate.of(2026, 8, 20), ocio, "cine");
    private final Gasto metroMayo = new Gasto(new BigDecimal("2"), LocalDate.of(2025, 5, 2), transporte, "metro");
    private final List<Gasto> gastos = List.of(busJulio, trenAgosto, cineAgosto, metroMayo);

    private List<Gasto> filtrar(Predicate<Gasto> filtro) {
        return gastos.stream().filter(filtro).toList();
    }

    @Test
    void ejemploDelEnunciadoTransporteEnJulioYAgosto() {
        Predicate<Gasto> filtro = FiltroGastos.combinar(List.of(
                FiltroGastos.porCategorias(Set.of(transporte)),
                FiltroGastos.porMeses(Set.of(Month.JULY, Month.AUGUST))));

        assertEquals(List.of(busJulio, trenAgosto), filtrar(filtro));
    }

    @Test
    void sinFiltrosPasanTodos() {
        assertEquals(gastos, filtrar(FiltroGastos.combinar(List.of())));
    }

    @Test
    void elIntervaloIncluyeLosDosExtremos() {
        Predicate<Gasto> filtro = FiltroGastos.porIntervalo(LocalDate.of(2026, 7, 3), LocalDate.of(2026, 8, 15));
        assertEquals(List.of(busJulio, trenAgosto), filtrar(filtro));
    }

    @Test
    void unIntervaloAlReves() {
        assertThrows(IllegalArgumentException.class,
                () -> FiltroGastos.porIntervalo(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 7, 1)));
    }

    @Test
    void totalesParaLasGraficas() {
        assertEquals(new BigDecimal("31.50"), ResumenGastos.total(gastos));

        Map<Categoria, BigDecimal> porCategoria = ResumenGastos.totalPorCategoria(gastos);
        assertEquals(new BigDecimal("23.50"), porCategoria.get(transporte));
        assertEquals(new BigDecimal("8.00"), porCategoria.get(ocio));

        Map<YearMonth, BigDecimal> porMes = ResumenGastos.totalPorMes(gastos);
        assertEquals(List.of(YearMonth.of(2025, 5), YearMonth.of(2026, 7), YearMonth.of(2026, 8)),
                List.copyOf(porMes.keySet()));
        assertEquals(new BigDecimal("28.00"), porMes.get(YearMonth.of(2026, 8)));
    }
}
