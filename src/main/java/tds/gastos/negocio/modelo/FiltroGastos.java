package tds.gastos.negocio.modelo;

import java.time.LocalDate;
import java.time.Month;
import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Filtros de gastos (HU-11 a HU-14). Cada filtro es un {@link Predicate} y se combinan con
 * {@code and}. Por ejemplo, "transporte en julio y agosto":
 *
 * <pre>
 *   porCategorias(Set.of(transporte)).and(porMeses(Set.of(Month.JULY, Month.AUGUST)))
 * </pre>
 */
public final class FiltroGastos {

    private FiltroGastos() {
    }

    /** Sin filtro: deja pasar todos los gastos. */
    public static Predicate<Gasto> todos() {
        return g -> true;
    }

    /** Gastos de alguno de esos meses, sea del año que sea. */
    public static Predicate<Gasto> porMeses(Set<Month> meses) {
        Set<Month> copia = Set.copyOf(Objects.requireNonNull(meses));
        return g -> copia.contains(g.getFecha().getMonth());
    }

    /**
     * Gastos entre dos fechas, las dos incluidas.
     *
     * @throws DatoInvalidoException si {@code desde} es posterior a {@code hasta}
     */
    public static Predicate<Gasto> porIntervalo(LocalDate desde, LocalDate hasta) {
        Objects.requireNonNull(desde, "Falta la fecha de inicio");
        Objects.requireNonNull(hasta, "Falta la fecha de fin");
        if (desde.isAfter(hasta)) {
            throw new DatoInvalidoException("fecha", "La fecha de inicio es posterior a la de fin");
        }
        return g -> g.estaEntre(desde, hasta);
    }

    /** Gastos de alguna de esas categorías. */
    public static Predicate<Gasto> porCategorias(Set<Categoria> categorias) {
        Set<Categoria> copia = Set.copyOf(Objects.requireNonNull(categorias));
        return g -> copia.contains(g.getCategoria());
    }

    /** Junta varios filtros: un gasto pasa si cumple todos. Sin filtros, pasan todos. */
    public static Predicate<Gasto> combinar(Collection<Predicate<Gasto>> filtros) {
        return filtros.stream().reduce(todos(), Predicate::and);
    }
}
