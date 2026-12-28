package tds.gastos.negocio.modelo;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/** Mes natural, del día 1 al último día del mes. */
public class PeriodoMensual implements PeriodoAlerta {

    @Override
    public LocalDate inicio(LocalDate fecha) {
        return fecha.withDayOfMonth(1);
    }

    @Override
    public LocalDate fin(LocalDate fecha) {
        return fecha.with(TemporalAdjusters.lastDayOfMonth());
    }

    @Override
    public String getNombre() {
        return "mensual";
    }
}
