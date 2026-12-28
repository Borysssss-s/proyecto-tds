package tds.gastos.negocio.modelo;

import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Gasto de una cuenta compartida: los datos de un gasto y la persona que lo ha pagado.
 *
 * Tiene un {@link Gasto} en vez de heredar de él. Así las gráficas, los filtros y las alertas, que
 * trabajan con gastos personales, nunca reciben uno compartido, y las comprobaciones de los
 * datos siguen en un solo sitio. Es inmutable, como Gasto.
 */
public final class GastoCompartido {

    private final Gasto gasto;
    private final Persona pagador;

    /** Gasto nuevo, todavía sin id. */
    public GastoCompartido(BigDecimal importe, LocalDate fecha, Categoria categoria, String descripcion,
            Persona pagador) {
        this(Gasto.SIN_GUARDAR, importe, fecha, categoria, descripcion, pagador);
    }

    /** @throws DatoInvalidoException si algún dato no es válido o falta el pagador */
    public GastoCompartido(long id, BigDecimal importe, LocalDate fecha, Categoria categoria, String descripcion,
            Persona pagador) {
        this(new Gasto(id, importe, fecha, categoria, descripcion), pagador);
    }

    private GastoCompartido(Gasto gasto, Persona pagador) {
        this.gasto = checkNotNull(gasto);
        if (pagador == null) {
            throw new DatoInvalidoException("pagador", "Hay que indicar quién ha pagado");
        }
        this.pagador = pagador;
    }

    /** El mismo gasto con el id que le ha asignado el repositorio al guardarlo. */
    public GastoCompartido conId(long nuevoId) {
        return new GastoCompartido(gasto.conId(nuevoId), pagador);
    }

    public long getId() {
        return gasto.getId();
    }

    public BigDecimal getImporte() {
        return gasto.getImporte();
    }

    public LocalDate getFecha() {
        return gasto.getFecha();
    }

    public Categoria getCategoria() {
        return gasto.getCategoria();
    }

    public String getDescripcion() {
        return gasto.getDescripcion();
    }

    public Persona getPagador() {
        return pagador;
    }

    public boolean pagadoPor(Persona persona) {
        return pagador.equals(persona);
    }

    /** Como en Gasto: dos gastos guardados son el mismo si tienen el mismo id. */
    @Override
    public boolean equals(Object o) {
        return o instanceof GastoCompartido otro && gasto.equals(otro.gasto);
    }

    @Override
    public int hashCode() {
        return gasto.hashCode();
    }

    @Override
    public String toString() {
        return gasto + " pagado por " + pagador;
    }
}
