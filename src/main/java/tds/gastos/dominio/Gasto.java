package tds.gastos.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Un gasto personal: importe, fecha, categoría y una descripción opcional.
 *
 * Los importes son {@link BigDecimal} con dos decimales: con double, 0.1 + 0.2 no da 0.3.
 * Los datos se pueden modificar (HU-02), pero siempre pasan por las mismas comprobaciones
 * que al crearlo, así que un gasto nunca queda en un estado incorrecto.
 */
public class Gasto {

    /** Identificador que asigna el repositorio al guardarlo; 0 mientras no se ha guardado. */
    private long id;
    private BigDecimal importe;
    private LocalDate fecha;
    private Categoria categoria;
    private String descripcion;

    public Gasto(BigDecimal importe, LocalDate fecha, Categoria categoria, String descripcion) {
        setImporte(importe);
        setFecha(fecha);
        setCategoria(categoria);
        setDescripcion(descripcion);
    }

    public long getId() {
        return id;
    }

    /**
     * Lo llama el repositorio al guardar el gasto por primera vez.
     *
     * @throws IllegalStateException si el gasto ya tenía identificador
     */
    public void setId(long id) {
        if (this.id != 0) {
            throw new IllegalStateException("El gasto ya tiene identificador: " + this.id);
        }
        if (id <= 0) {
            throw new IllegalArgumentException("El identificador debe ser positivo");
        }
        this.id = id;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    /** @throws IllegalArgumentException si el importe no es positivo */
    public void setImporte(BigDecimal importe) {
        Objects.requireNonNull(importe, "El importe es obligatorio");
        if (importe.signum() <= 0) {
            throw new IllegalArgumentException("El importe debe ser positivo");
        }
        this.importe = importe.setScale(2, RoundingMode.HALF_EVEN);
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = Objects.requireNonNull(fecha, "La fecha es obligatoria");
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = Objects.requireNonNull(categoria, "La categoría es obligatoria");
    }

    public String getDescripcion() {
        return descripcion;
    }

    /** Una descripción nula se guarda como texto vacío. */
    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion == null ? "" : descripcion.strip();
    }

    /** ¿La fecha del gasto está entre {@code desde} y {@code hasta}, los dos incluidos? */
    public boolean estaEntre(LocalDate desde, LocalDate hasta) {
        return !fecha.isBefore(desde) && !fecha.isAfter(hasta);
    }

    @Override
    public String toString() {
        return fecha + " " + importe + " € (" + categoria + ") " + descripcion;
    }
}
