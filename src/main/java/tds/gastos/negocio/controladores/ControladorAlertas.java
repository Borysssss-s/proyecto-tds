package tds.gastos.negocio.controladores;

import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;

import tds.gastos.adapters.repository.AlertaRepository;
import tds.gastos.adapters.repository.CategoriaRepository;
import tds.gastos.adapters.repository.GastoRepository;
import tds.gastos.adapters.repository.NotificacionRepository;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.Notificacion;
import tds.gastos.negocio.modelo.PeriodoAlerta;

/**
 * Controlador de las alertas y del historial de notificaciones (HU-15 a HU-18).
 * Escucha los gastos que se registran o se modifican para comprobar los límites.
 */
public class ControladorAlertas implements GastoListener {

    private final AlertaRepository repositorioAlertas;
    private final NotificacionRepository repositorioNotificaciones;
    private final GastoRepository repositorioGastos;
    private final CategoriaRepository repositorioCategorias;

    public ControladorAlertas(AlertaRepository repositorioAlertas, NotificacionRepository repositorioNotificaciones,
            GastoRepository repositorioGastos, CategoriaRepository repositorioCategorias) {
        this.repositorioAlertas = checkNotNull(repositorioAlertas);
        this.repositorioNotificaciones = checkNotNull(repositorioNotificaciones);
        this.repositorioGastos = checkNotNull(repositorioGastos);
        this.repositorioCategorias = checkNotNull(repositorioCategorias);
    }

    /**
     * Crea y guarda una alerta (HU-15).
     *
     * @param categoria la categoría vigilada, o {@code null} para todas
     * @throws DatoInvalidoException si falta algún dato, el límite no es positivo o la categoría no existe
     */
    public Alerta crearAlerta(BigDecimal limite, PeriodoAlerta periodo, Categoria categoria) {
        Alerta alerta = new Alerta(limite, periodo, categoria);
        if (categoria != null) {
            repositorioCategorias.comprobarQueExiste(categoria);
        }
        repositorioAlertas.addAlerta(alerta);
        return alerta;
    }

    /** Borra la alerta; las notificaciones que ya generó se quedan en el historial (HU-18). */
    public void borrarAlerta(Alerta alerta) {
        repositorioAlertas.removeAlerta(alerta.getId());
    }

    public List<Alerta> getAlertas() {
        return repositorioAlertas.getAlertas();
    }

    /** HU-16: guarda una notificación por cada alerta cuyo límite se supera con el gasto nuevo. */
    @Override
    public void gastoRegistrado(Gasto nuevo) {
        notificar((alerta, gastos) -> alerta.comprobar(gastos, nuevo));
    }

    /** Subir el importe de un gasto, o cambiarlo de fecha o de categoría, también puede superar un límite. */
    @Override
    public void gastoModificado(Gasto antes, Gasto despues) {
        notificar((alerta, gastos) -> alerta.comprobarModificacion(gastos, antes, despues));
    }

    private void notificar(BiFunction<Alerta, List<Gasto>, Optional<Notificacion>> comprobacion) {
        List<Alerta> alertas = getAlertas();
        if (alertas.isEmpty()) {
            return;
        }
        List<Gasto> gastos = repositorioGastos.getGastos();
        alertas.stream()
                .map(alerta -> comprobacion.apply(alerta, gastos))
                .flatMap(Optional::stream)
                .forEach(repositorioNotificaciones::addNotificacion);
    }

    /** Historial completo, de la más reciente a la más antigua (HU-17). */
    public List<Notificacion> getNotificaciones() {
        return repositorioNotificaciones.getNotificaciones();
    }

    /** Las notificaciones creadas después de la que tiene ese id, para avisar solo de las nuevas. */
    public List<Notificacion> getNotificacionesPosteriores(long id) {
        return getNotificaciones().stream().filter(n -> n.getId() > id).toList();
    }

    /** Id de la última notificación creada, o 0 si no hay ninguna. */
    public long getUltimaNotificacion() {
        return getNotificaciones().stream().mapToLong(Notificacion::getId).max().orElse(0);
    }

    public long getNumeroNoLeidas() {
        return getNotificaciones().stream().filter(n -> !n.isLeida()).count();
    }

    /** Al abrir una notificación queda como leída (HU-17). */
    public void marcarLeida(Notificacion notificacion) {
        if (!notificacion.isLeida()) {
            notificacion.marcarLeida();
            repositorioNotificaciones.updateNotificacion(notificacion);
        }
    }
}
