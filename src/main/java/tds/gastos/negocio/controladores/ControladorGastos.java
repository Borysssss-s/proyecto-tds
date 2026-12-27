package tds.gastos.negocio.controladores;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import tds.gastos.adapters.repository.CategoriaRepository;
import tds.gastos.adapters.repository.GastoRepository;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.Gasto;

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
	
	public ControladorGastos(GastoRepository repositorioGastos, CategoriaRepository repositorioCategorias) {
		this.repositorioGastos = checkNotNull(repositorioGastos);
		this.repositorioCategorias = checkNotNull(repositorioCategorias);
		
		/* Las categorías predefinidas están disponibles desde el primer arranque. */
		Categoria.getPredefinidas().forEach(repositorioCategorias::addCategoria);
	}
	
	/*
	 *  HU-01. Si algún dato es incorrecto o la categoría no existe, lanza DatoInvalidoException con el
	 *  campo que falla y no guarda nada. Si no, el gasto queda guardado y se devuelve con su id.
	 */
	public Gasto registrarGasto(BigDecimal importe, LocalDate fecha, Categoria categoria, String descripcion) {
		Gasto gasto = new Gasto(importe, fecha, categoria, descripcion);
		comprobarExistenciaCategoria(categoria);
		return repositorioGastos.addGasto(gasto);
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
	
	private void comprobarExistenciaCategoria(Categoria categoria) {
		if (!repositorioCategorias.getCategorias().contains(categoria)) {
			throw new DatoInvalidoException("categoría", "La categoría \"" + categoria + "\" no existe");
		}
	}
}
