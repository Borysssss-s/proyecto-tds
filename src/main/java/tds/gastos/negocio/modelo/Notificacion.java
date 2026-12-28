package tds.gastos.negocio.modelo;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Aviso que genera una alerta al superarse su límite.
 *
 * Guarda su propio texto y no depende de la alerta: si el usuario borra la alerta,
 * el historial de notificaciones se conserva (HU-17 y HU-18).
 */
public class Notificacion {

    private long id;
    private final LocalDateTime fecha;
    private final String mensaje;
    private boolean leida;

    public Notificacion(LocalDateTime fecha, String mensaje) {
        this(fecha, mensaje, false);
    }

    /** Para reconstruir notificaciones guardadas en la base de datos. */
    public Notificacion(LocalDateTime fecha, String mensaje, boolean leida) {
        this.fecha = Objects.requireNonNull(fecha, "La notificación necesita una fecha");
        this.mensaje = Objects.requireNonNull(mensaje, "La notificación necesita un mensaje");
        this.leida = leida;
    }

    public void marcarLeida() {
        leida = true;
    }

    public long getId() {
        return id;
    }

    /** Lo llama el repositorio al guardar la notificación por primera vez. */
    public void setId(long id) {
        if (this.id != 0) {
            throw new IllegalStateException("La notificación ya tiene identificador: " + this.id);
        }
        this.id = id;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getMensaje() {
        return mensaje;
    }

    public boolean isLeida() {
        return leida;
    }

    @Override
    public String toString() {
        return fecha + " " + mensaje;
    }
}
