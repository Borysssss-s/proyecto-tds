package tds.gastos.negocio.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;

/**
 * Límite de gasto por periodo (semanal o mensual), opcionalmente de una sola categoría.
 * Por ejemplo: "avisar si superamos los 100 euros al mes en videojuegos".
 *
 * <p>Avisa una sola vez por periodo: solo cuando un gasto hace <em>cruzar</em> el límite,
 * es decir, el total sin ese gasto no lo superaba y con él sí. Los gastos siguientes del
 * mismo periodo ya no generan más avisos.</p>
 */
public class Alerta {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private long id;
    private final BigDecimal limite;
    private final PeriodoAlerta periodo;
    private final Categoria categoria; // null: la alerta cuenta todas las categorías

    /**
     * @param categoria la categoría vigilada, o {@code null} para todas
     * @throws IllegalArgumentException si el límite no es positivo
     */
    public Alerta(BigDecimal limite, PeriodoAlerta periodo, Categoria categoria) {
        Objects.requireNonNull(limite, "La alerta necesita un límite");
        if (limite.signum() <= 0) {
            throw new IllegalArgumentException("El límite de la alerta debe ser positivo");
        }
        this.limite = limite.setScale(2, RoundingMode.HALF_EVEN);
        this.periodo = Objects.requireNonNull(periodo, "La alerta necesita un periodo");
        this.categoria = categoria;
    }

    /**
     * Comprueba si el gasto {@code nuevo} hace que se supere el límite.
     *
     * @param gastos los gastos registrados; puede incluir o no a {@code nuevo}
     * @param nuevo  el gasto que se acaba de registrar
     * @return la notificación si el límite se acaba de superar; vacío en otro caso
     */
    public Optional<Notificacion> comprobar(Collection<? extends Gasto> gastos, Gasto nuevo) {
        if (!afecta(nuevo)) {
            return Optional.empty();
        }
        LocalDate inicio = periodo.inicio(nuevo.getFecha());
        LocalDate fin = periodo.fin(nuevo.getFecha());

        BigDecimal totalAntes = gastos.stream()
                .filter(g -> !g.equals(nuevo))
                .filter(this::afecta)
                .filter(g -> g.estaEntre(inicio, fin))
                .map(Gasto::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalDespues = totalAntes.add(nuevo.getImporte());

        boolean acabaDeSuperarlo = totalAntes.compareTo(limite) <= 0 && totalDespues.compareTo(limite) > 0;
        if (!acabaDeSuperarlo) {
            return Optional.empty();
        }
        return Optional.of(new Notificacion(LocalDateTime.now(), mensaje(totalDespues, inicio, fin)));
    }

    /** ¿Este gasto cuenta para la alerta? Sí, si no tiene categoría o es la misma. */
    private boolean afecta(Gasto gasto) {
        return categoria == null || categoria.equals(gasto.getCategoria());
    }

    private String mensaje(BigDecimal total, LocalDate inicio, LocalDate fin) {
        return String.format("Superado el límite %s de %s €%s: llevas %s € entre el %s y el %s",
                periodo.getNombre(), limite, categoria == null ? "" : " en " + categoria,
                total, inicio.format(FORMATO_FECHA), fin.format(FORMATO_FECHA));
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
        return "Límite " + periodo.getNombre() + " de " + limite + " €"
                + (categoria == null ? "" : " en " + categoria);
    }
}
