package tds.gastos.dominio;

import java.time.LocalDate;

/**
 * Periodo en el que una alerta suma los gastos (patrón Estrategia, obligatorio en el enunciado).
 *
 * La alerta no sabe qué es una semana o un mes: le pide al periodo dónde empieza y dónde
 * acaba el periodo de una fecha. Para añadir, por ejemplo, un periodo anual basta con
 * una clase nueva, sin tocar {@link Alerta}.
 */
public interface PeriodoAlerta {

    /** Primer día del periodo al que pertenece {@code fecha}. */
    LocalDate inicio(LocalDate fecha);

    /** Último día (incluido) del periodo al que pertenece {@code fecha}. */
    LocalDate fin(LocalDate fecha);

    /** Nombre para mostrar y guardar: "semanal", "mensual"... */
    String getNombre();
}
