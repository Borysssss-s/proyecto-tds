package tds.gastos.negocio.modelo;

import java.time.LocalDate;
import java.util.List;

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

    /** Los periodos que se ofrecen al crear una alerta. Un periodo nuevo se añade aquí. */
    static List<PeriodoAlerta> disponibles() {
        return List.of(new PeriodoSemanal(), new PeriodoMensual());
    }

    /**
     * Devuelve el periodo con ese nombre; lo usa el repositorio al leer una alerta guardada.
     *
     * @throws IllegalArgumentException si no hay ningún periodo con ese nombre
     */
    static PeriodoAlerta porNombre(String nombre) {
        return disponibles().stream()
                .filter(p -> p.getNombre().equals(nombre))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Periodo de alerta desconocido: " + nombre));
    }
}
