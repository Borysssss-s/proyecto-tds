package tds.gastos.negocio.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/*
 *  Un gasto personal.
 *  
 *  Es inmutable: modificar un gasto (HU-02) es crear otro con el mismo id y los datos 
 *  nuevos, y guardarlo en el repositorio
 */
public final class Gasto {
	
	/* Valor del id de un gasto que todavía no se ha guardado. */
	public static final long SIN_GUARDAR = 0;
	
	private final long id;
	private final BigDecimal importe;
	private final LocalDate fecha;
	private final Categoria categoria;
	private final String descripcion;
	
	/* Gasto nuevo, todavía sin id. */
	public Gasto(BigDecimal importe, LocalDate fecha, Categoria categoria, String descripcion) {
		this(SIN_GUARDAR, importe, fecha, categoria, descripcion);
	}
	
	public Gasto(long id, BigDecimal importe, LocalDate fecha, Categoria categoria, String descripcion) {
		/* Un id negativo no es un fallo del usuario, por eso no es DatoInvalidoException. */
		if (id < 0) {
			throw new IllegalArgumentException("El id no puede ser negativo: " + id);
		}
		
		/* Error del usuario (HU-01, criterio 2). */
		if (importe == null) {
			throw new DatoInvalidoException("importe", "El importe es obligatorio");
		}
		
		/*  Siempre dos decimales, ya que en BigDecimal 10 y 10.00 no son equals, y con este redondeo se guardan y
		 *  se comparan igual. Se valida después de redondear.
		 */
		BigDecimal importeRedondeado = importe.setScale(2, RoundingMode.HALF_UP);
		if (importeRedondeado.signum() <= 0) {
			throw new DatoInvalidoException("importe", "El importe debe ser positivo");
		}
		
		if (fecha == null) {
	        throw new DatoInvalidoException("fecha", "La fecha es obligatoria");
		}
		 
	    if (categoria == null) {
	        throw new DatoInvalidoException("categoría", "La categoría es obligatoria");
	    }
	    
	    this.id = id;
	    this.importe = importeRedondeado;
	    this.fecha = fecha;
	    this.categoria = categoria;
	    /* La descripción es opcional. */
	    this.descripcion = descripcion == null ? "" : descripcion.strip();
	}
	
	/* Mismo gasto con el id que le ha asignado el repositorio al guardarlo. */
	public Gasto conId(long nuevoId) {
		return new Gasto(nuevoId, importe, fecha, categoria, descripcion);
	}

	public long getId() {
		return id;
	}

	public BigDecimal getImporte() {
		return importe;
	}

	public LocalDate getFecha() {
		return fecha;
	}

	public Categoria getCategoria() {
		return categoria;
	}

	public String getDescripcion() {
		return descripcion;
	}
	
	/* true si la fecha del gasto está entre desde y hasta, los dos incluidos. */
	public boolean estaEntre(LocalDate desde, LocalDate hasta) {
		return !fecha.isBefore(desde) && !fecha.isAfter(hasta);
	}
	
	/*
	 *  Dos gastos guardados son el mismo si tienen el mismo id, aunque sus datos difieran
	 *  (por ejemplo, antes y después de modificarlo). Un gasto sin guardar todavía no tiene 
	 *  identidad y solo es igual a sí mismo. Como la clase es inmutable, el id de una instancia 
	 *  nunca cambia y el hashCode es estable.
	 */
	@Override
	public boolean equals(Object o) {
		return this == o || (o instanceof Gasto otro && id != SIN_GUARDAR && id == otro.id);
	}
	
	@Override
	public int hashCode() {
		return id != SIN_GUARDAR ? Long.hashCode(id) : System.identityHashCode(this);
	}
	
	@Override
	public String toString() {
		 return "Gasto[" + id + ", " + importe + " €, " + fecha + ", " + categoria + ", " + descripcion + "]";
	}
	
}
