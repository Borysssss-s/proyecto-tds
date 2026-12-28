package tds.gastos.negocio.controladores;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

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
import tds.gastos.negocio.modelo.ResumenGastos;

/*
 *  Controlador de la aplicación: recibe las operaciones de negocio (una por historia de usuario) de la ventana
 *  y de la línea de comandos y las coordina. No contiene reglas de dominio ni SQL.
 *
 *  Depende de las interfaces de los repositorios, que recibe por constructor.
 */
public class ControladorGastos {
	
	/* Más recientes primero: a igual fecha, el último registrado primero. */
	private static final Comparator<Gasto> MAS_RECIENTES_PRIMERO = 
			Comparator.comparing(Gasto::getFecha)
					  .thenComparing(Gasto::getId)
					  .reversed();
	
	/* Total de una lista vacía: 0.00, con los mismos dos decimales que los importes. */
	private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2);
	
	private final GastoRepository repositorioGastos;
	private final CategoriaRepository repositorioCategorias;
	private final AlertaRepository repositorioAlertas;
	private final NotificacionRepository repositorioNotificaciones;
	
	public ControladorGastos(GastoRepository repositorioGastos, CategoriaRepository repositorioCategorias,
			AlertaRepository repositorioAlertas, NotificacionRepository repositorioNotificaciones) {
		this.repositorioGastos = checkNotNull(repositorioGastos);
		this.repositorioCategorias = checkNotNull(repositorioCategorias);
		this.repositorioAlertas = checkNotNull(repositorioAlertas);
		this.repositorioNotificaciones = checkNotNull(repositorioNotificaciones);
		
		/* Las categorías predefinidas están disponibles desde el primer arranque. */
		Categoria.getPredefinidas().forEach(repositorioCategorias::addCategoria);
	}
	
	/*
	 *  HU-01. Si algún dato es incorrecto o la categoría no existe, lanza DatoInvalidoException con el
	 *  campo que falla y no guarda nada. Si no, el gasto queda guardado y se devuelve con su id.
	 *  Después se comprueban las alertas: los avisos que salgan quedan sin leer en el historial (HU-16).
	 */
	public Gasto registrarGasto(BigDecimal importe, LocalDate fecha, Categoria categoria, String descripcion) {
		Gasto gasto = new Gasto(importe, fecha, categoria, descripcion);
		comprobarExistenciaCategoria(categoria);
		Gasto guardado = repositorioGastos.addGasto(gasto);
		comprobarAlertas(guardado);
		return guardado;
	}
	
	/*
	 *  HU-02. Precondición: id es el de un gasto guardado (no SIN_GUARDAR). Los gastos son inmutables, así que
	 *  modificar es crear otro con el mismo id y sustituirlo. Si el gasto ya no existe lanza DatoInvalidoException.
	 */
	public Gasto modificarGasto(long id, BigDecimal importe, LocalDate fecha, Categoria categoria, String descripcion) {
		checkArgument(id != Gasto.SIN_GUARDAR, "Hay que indicar el id del gasto que se modifica");
		Gasto modificado = new Gasto(id, importe, fecha, categoria, descripcion);
		comprobarExistenciaCategoria(categoria);
		
		if (!repositorioGastos.updateGasto(modificado)) {
			throw new DatoInvalidoException("gasto", "El gasto ya no existe");
		}
		
		return modificado;
	}
	
	/* HU-03. Precondición: id es el de un gasto guardado. Si ya no existe, lanza DatoInvalidoException. */
	public void borrarGasto(long id) {
		checkArgument(id != Gasto.SIN_GUARDAR, "Hay que indicar el id del gasto que se borra");
		
		if (!repositorioGastos.removeGasto(id)) {
			throw new DatoInvalidoException("gasto", "El gasto ya no existe");
		}
	}
	
	public Optional<Gasto> buscarGasto(long id) {
		return repositorioGastos.findById(id);
	}
	
	/* Todos los gastos, del más reciente al más antiguo. La lista devuelta no se puede modificar. */
	public List<Gasto> getGastos() {
		return getGastos(gasto -> true);
	}
	
	/*
	 *  Los gastos que cumplen el filtro, del más reciente al más antiguo.
	 *  Precondición: filtro no es null.
	 */
	public List<Gasto> getGastos(Predicate<Gasto> filtro) {
		checkNotNull(filtro, "filtro");
		return repositorioGastos.getGastos().stream()
											.filter(filtro)
											.sorted(MAS_RECIENTES_PRIMERO)
											.toList();
	}
	
	/*
	 *  Suma los importes de los gastos de la lista (el total de HU-07), que puede venir ya filtrada.
	 *  Una lista vacía suma 0.00. Precondición: gastos no es null.
	 */
	public BigDecimal getTotal(List<Gasto> gastos) {
		checkNotNull(gastos, "gastos");
		return gastos.stream()
					 .map(Gasto::getImporte)
					 .reduce(CERO, BigDecimal::add);
	}
	
	/* HU-04. Si el nombre está vacío o ya existe una categoría igual, lanza DatoInvalidoException. */
	public Categoria crearCategoria(String nombre) {
		Categoria categoria = new Categoria(nombre);
		if (!repositorioCategorias.addCategoria(categoria)) {
			throw new DatoInvalidoException("categoría", "Ya existe una categoría llamada \"" + categoria.getNombre() + "\"");
		}
		
		return categoria;
	}
	
	public List<Categoria> getCategorias() {
		return repositorioCategorias.getCategorias();
	}
	
	/* Datos de las gráficas de barras y circular (HU-08 y HU-09). */
	public Map<Categoria, BigDecimal> getTotalPorCategoria(Predicate<Gasto> filtro) {
		return ResumenGastos.totalPorCategoria(getGastos(filtro));
	}
	
	/* Gastos de un mes agrupados por día, para el calendario (HU-10). Solo salen los días con gastos. */
	public SortedMap<LocalDate, List<Gasto>> getGastosPorDia(Predicate<Gasto> filtro, YearMonth mes) {
		return getGastos(filtro).stream()
								.filter(g -> YearMonth.from(g.getFecha()).equals(mes))
								.collect(Collectors.groupingBy(Gasto::getFecha, TreeMap::new, Collectors.toList()));
	}
	
	/*
	 *  HU-15. categoria es la vigilada, o null para todas. Si la categoría no existe lanza DatoInvalidoException,
	 *  y si el límite no es positivo, IllegalArgumentException.
	 */
	public Alerta crearAlerta(BigDecimal limite, PeriodoAlerta periodo, Categoria categoria) {
		Alerta alerta = new Alerta(limite, periodo, categoria);
		if (categoria != null) {
			comprobarExistenciaCategoria(categoria);
		}
		
		repositorioAlertas.addAlerta(alerta);
		return alerta;
	}
	
	/* HU-18. Las notificaciones que ya generó se quedan en el historial. */
	public void borrarAlerta(Alerta alerta) {
		repositorioAlertas.removeAlerta(alerta.getId());
	}
	
	public List<Alerta> getAlertas() {
		return repositorioAlertas.getAlertas();
	}
	
	/* HU-17. Historial completo, de la más reciente a la más antigua. */
	public List<Notificacion> getNotificaciones() {
		return repositorioNotificaciones.getNotificaciones();
	}
	
	public long getNumeroNoLeidas() {
		return getNotificaciones().stream().filter(n -> !n.isLeida()).count();
	}
	
	/* HU-17. Al abrir una notificación queda como leída. */
	public void marcarLeida(Notificacion notificacion) {
		if (!notificacion.isLeida()) {
			notificacion.marcarLeida();
			repositorioNotificaciones.updateNotificacion(notificacion);
		}
	}
	
	/* HU-16. Guarda una notificación por cada alerta cuyo límite se supera con el gasto recién guardado. */
	private void comprobarAlertas(Gasto nuevo) {
		List<Gasto> gastos = repositorioGastos.getGastos();
		repositorioAlertas.getAlertas().stream()
									   .map(alerta -> alerta.comprobar(gastos, nuevo))
									   .flatMap(Optional::stream)
									   .forEach(repositorioNotificaciones::addNotificacion);
	}
	
	private void comprobarExistenciaCategoria(Categoria categoria) {
		if (!repositorioCategorias.getCategorias().contains(categoria)) {
			throw new DatoInvalidoException("categoría", "La categoría \"" + categoria + "\" no existe");
		}
	}
}
