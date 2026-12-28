package tds.gastos.negocio.modelo;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Cálculos sobre una lista de gastos para las gráficas (HU-08 y HU-09).
 * Todo con streams y colectores, sin bucles.
 */
public final class ResumenGastos {

    private ResumenGastos() {
    }

    /** Total por categoría: los datos de la gráfica de barras y de la circular. */
    public static Map<Categoria, BigDecimal> totalPorCategoria(Collection<? extends Gasto> gastos) {
        return gastos.stream()
                .collect(Collectors.groupingBy(Gasto::getCategoria,
                        Collectors.reducing(BigDecimal.ZERO, Gasto::getImporte, BigDecimal::add)));
    }

    /** Total por mes, ordenado del más antiguo al más reciente. */
    public static Map<YearMonth, BigDecimal> totalPorMes(Collection<? extends Gasto> gastos) {
        return gastos.stream()
                .collect(Collectors.groupingBy(g -> YearMonth.from(g.getFecha()), TreeMap::new,
                        Collectors.reducing(BigDecimal.ZERO, Gasto::getImporte, BigDecimal::add)));
    }
}
