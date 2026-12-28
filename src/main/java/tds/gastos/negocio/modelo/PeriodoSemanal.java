package tds.gastos.negocio.modelo;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/** Semana de lunes a domingo. */
public class PeriodoSemanal implements PeriodoAlerta {

    @Override
    public LocalDate inicio(LocalDate fecha) {
        return fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    @Override
    public LocalDate fin(LocalDate fecha) {
        return fecha.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
    }

    @Override
    public String getNombre() {
        return "semanal";
    }
}
