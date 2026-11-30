package tds.gastos.negocio.controladores;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import tds.gastos.dominio.Alerta;
import tds.gastos.dominio.Categoria;
import tds.gastos.dominio.Gasto;
import tds.gastos.dominio.Notificacion;
import tds.gastos.dominio.PeriodoAlerta;
import tds.gastos.dominio.ResumenGastos;
import tds.gastos.persistencia.RepositorioAlertas;
import tds.gastos.persistencia.RepositorioGastos;
import tds.gastos.persistencia.RepositorioNotificaciones;

/**
 * Controlador de la aplicación (patrón Controlador de GRASP): ofrece las operaciones de negocio
 * (una por historia de usuario) que invocan la interfaz gráfica y la línea de comandos.
 *
 * Recibe los repositorios por constructor; {@code ConfiguracionImpl} le pasa los de JDBC y las
 * pruebas pueden pasarle otros. Aquí está la parte del bloque B2: consulta, filtros y alertas.
 * Registrar, modificar y borrar gastos, cuentas compartidas e importación son del bloque B1.
 */
public class ControladorGastos {

    /** Orden de la tabla (HU-07): del gasto más reciente al más antiguo. */
    private static final Comparator<Gasto> MAS_RECIENTE_PRIMERO =
            Comparator.comparing(Gasto::getFecha).thenComparing(Gasto::getId).reversed();

    private final RepositorioGastos repoGastos;
    private final RepositorioAlertas repoAlertas;
    private final RepositorioNotificaciones repoNotificaciones;

    public ControladorGastos(RepositorioGastos repoGastos, RepositorioAlertas repoAlertas,
            RepositorioNotificaciones repoNotificaciones) {
        this.repoGastos = Objects.requireNonNull(repoGastos);
        this.repoAlertas = Objects.requireNonNull(repoAlertas);
        this.repoNotificaciones = Objects.requireNonNull(repoNotificaciones);
    }

    // ---------------------------------------------------------------- Consulta (HU-07 a HU-14)

    /** Gastos que cumplen el filtro, del más reciente al más antiguo. */
    public List<Gasto> getGastos(Predicate<Gasto> filtro) {
        return repoGastos.getGastos().stream()
                .filter(filtro)
                .sorted(MAS_RECIENTE_PRIMERO)
                .toList();
    }

    public BigDecimal getTotal(Predicate<Gasto> filtro) {
        return ResumenGastos.total(getGastos(filtro));
    }

    /** Datos de las gráficas de barras y circular (HU-08 y HU-09). */
    public Map<Categoria, BigDecimal> getTotalPorCategoria(Predicate<Gasto> filtro) {
        return ResumenGastos.totalPorCategoria(getGastos(filtro));
    }

    /**
     * Gastos de un mes agrupados por día, para el calendario (HU-10). Solo salen los días con gastos.
     * Respeta el mismo filtro que la tabla y las gráficas.
     */
    public SortedMap<LocalDate, List<Gasto>> getGastosPorDia(Predicate<Gasto> filtro, YearMonth mes) {
        return getGastos(filtro).stream()
                .filter(g -> YearMonth.from(g.getFecha()).equals(mes))
                .collect(Collectors.groupingBy(Gasto::getFecha, TreeMap::new, Collectors.toList()));
    }

    /**
     * Categorías para el filtro: las predefinidas y las que tengan los gastos, por nombre.
     * Cuando el bloque B1 tenga su repositorio de categorías, saldrán de ahí.
     */
    public List<Categoria> getCategorias() {
        return Stream.concat(Categoria.predefinidas().stream(),
                        repoGastos.getGastos().stream().map(Gasto::getCategoria))
                .distinct()
                .sorted(Comparator.comparing(c -> c.getNombre().toLowerCase()))
                .toList();
    }

    // ---------------------------------------------------------------- Alertas (HU-15 a HU-18)

    /**
     * Crea y guarda una alerta (HU-15).
     *
     * @param categoria la categoría vigilada, o {@code null} para todas
     * @throws IllegalArgumentException si el límite no es positivo
     */
    public Alerta crearAlerta(BigDecimal limite, PeriodoAlerta periodo, Categoria categoria) {
        Alerta alerta = new Alerta(limite, periodo, categoria);
        repoAlertas.guardar(alerta);
        return alerta;
    }

    /** Borra la alerta; las notificaciones que ya generó se quedan en el historial (HU-18). */
    public void borrarAlerta(Alerta alerta) {
        repoAlertas.borrar(alerta);
    }

    public List<Alerta> getAlertas() {
        return repoAlertas.getAlertas();
    }

    /**
     * Comprueba todas las alertas con un gasto que se acaba de registrar y guarda las
     * notificaciones que salgan (HU-16).
     *
     * <p>Lo llama el registro de gastos del bloque B1 justo después de guardar el gasto.
     * La vista usa lo que devuelve para avisar al usuario en ese momento.</p>
     *
     * @return las notificaciones nuevas; vacía si no se ha superado ningún límite
     */
    public List<Notificacion> comprobarAlertas(Gasto nuevo) {
        List<Gasto> gastos = repoGastos.getGastos();
        List<Notificacion> nuevas = repoAlertas.getAlertas().stream()
                .map(alerta -> alerta.comprobar(gastos, nuevo))
                .flatMap(Optional::stream)
                .toList();
        nuevas.forEach(repoNotificaciones::guardar);
        return nuevas;
    }

    /** Historial completo, de la más reciente a la más antigua (HU-17). */
    public List<Notificacion> getNotificaciones() {
        return repoNotificaciones.getNotificaciones();
    }

    public long getNumeroNoLeidas() {
        return getNotificaciones().stream().filter(n -> !n.isLeida()).count();
    }

    /** Al abrir una notificación queda como leída (HU-17). */
    public void marcarLeida(Notificacion notificacion) {
        if (!notificacion.isLeida()) {
            notificacion.marcarLeida();
            repoNotificaciones.actualizar(notificacion);
        }
    }
}
