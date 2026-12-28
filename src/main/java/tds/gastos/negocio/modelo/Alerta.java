package tds.gastos.negocio.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Límite de gasto por periodo (semanal o mensual), opcionalmente de una sola categoría.
 * Por ejemplo: "avisar si superamos los 100 euros al mes en videojuegos".
 *
 * <p>Avisa una sola vez por periodo: solo cuando un gasto hace <em>cruzar</em> el límite,
 * es decir, el total sin ese gasto no lo superaba y con él sí. Los gastos siguientes del
 * mismo periodo ya no generan más avisos.</p>
 */
public class Alerta {

    private long id;
    private final BigDecimal limite;
    private final PeriodoAlerta periodo;
    private final Categoria categoria; // null: la alerta cuenta todas las categorías

    /**
     * @param categoria la categoría vigilada, o {@code null} para todas
     * @throws DatoInvalidoException si falta el límite o el periodo, o si el límite no es positivo
     */
    public Alerta(BigDecimal limite, PeriodoAlerta periodo, Categoria categoria) {
        if (limite == null) {
            throw new DatoInvalidoException("límite", "La alerta necesita un límite");
        }
        BigDecimal limiteRedondeado = limite.setScale(2, RoundingMode.HALF_UP);
        if (limiteRedondeado.signum() <= 0) {
            throw new DatoInvalidoException("límite", "El límite de la alerta debe ser positivo");
        }
        if (periodo == null) {
            throw new DatoInvalidoException("periodo", "La alerta necesita un periodo");
        }
        this.limite = limiteRedondeado;
        this.periodo = periodo;
        this.categoria = categoria;
    }

    /**
     * Comprueba si el gasto {@code nuevo} hace que se supere el límite.
     *
     * @param gastos los gastos registrados; puede incluir o no a {@code nuevo}
     * @param nuevo  el gasto que se acaba de registrar
     * @return la notificación si el límite se acaba de superar; vacío en otro caso
     */
    public Optional<Notificacion> comprobar(Collection<Gasto> gastos, Gasto nuevo) {
        return comprobar(gastos, Optional.empty(), nuevo);
    }

    /**
     * Comprueba si el límite se supera al modificar un gasto.
     *
     * @param gastos   los gastos registrados; puede incluir o no a {@code despues}
     * @param antes    el gasto como estaba
     * @param despues  el mismo gasto con los datos nuevos
     */
    public Optional<Notificacion> comprobarModificacion(Collection<Gasto> gastos, Gasto antes, Gasto despues) {
        return comprobar(gastos, Optional.of(antes), despues);
    }

    private Optional<Notificacion> comprobar(Collection<Gasto> gastos, Optional<Gasto> antes, Gasto nuevo) {
        LocalDate inicio = periodo.inicio(nuevo.getFecha());
        LocalDate fin = periodo.fin(nuevo.getFecha());
        Predicate<Gasto> cuenta = g -> afecta(g) && g.estaEntre(inicio, fin);
        if (!cuenta.test(nuevo)) {
            return Optional.empty();
        }

        BigDecimal otros = sumar(gastos.stream().filter(g -> !g.equals(nuevo)).filter(cuenta));
        BigDecimal totalAntes = otros.add(sumar(antes.stream().filter(cuenta)));
        BigDecimal totalDespues = otros.add(nuevo.getImporte());

        boolean acabaDeSuperarlo = totalAntes.compareTo(limite) <= 0 && totalDespues.compareTo(limite) > 0;
        if (!acabaDeSuperarlo) {
            return Optional.empty();
        }
        return Optional.of(new Notificacion(LocalDateTime.now(), mensaje(totalDespues, inicio, fin)));
    }

    private static BigDecimal sumar(Stream<Gasto> gastos) {
        return gastos.map(Gasto::getImporte).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** ¿Este gasto cuenta para la alerta? Sí, si no tiene categoría o es la misma. */
    private boolean afecta(Gasto gasto) {
        return categoria == null || categoria.equals(gasto.getCategoria());
    }

    private String mensaje(BigDecimal total, LocalDate inicio, LocalDate fin) {
        return String.format("Superado el límite %s de %s%s: llevas %s entre el %s y el %s",
                periodo.getNombre(), Formato.euros(limite), categoria == null ? "" : " en " + categoria,
                Formato.euros(total), Formato.fecha(inicio), Formato.fecha(fin));
    }

    public long getId() {
        return id;
    }

    /** Lo llama el repositorio al guardar la alerta por primera vez. */
    public void setId(long id) {
        if (this.id != 0) {
            throw new IllegalStateException("La alerta ya tiene identificador: " + this.id);
        }
        this.id = id;
    }

    public BigDecimal getLimite() {
        return limite;
    }

    public PeriodoAlerta getPeriodo() {
        return periodo;
    }

    public Optional<Categoria> getCategoria() {
        return Optional.ofNullable(categoria);
    }

    @Override
    public String toString() {
        return "Límite " + periodo.getNombre() + " de " + Formato.euros(limite)
                + (categoria == null ? "" : " en " + categoria);
    }
}
