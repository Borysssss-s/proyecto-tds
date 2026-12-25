package tds.gastos.negocio.modelo;

import java.util.List;
import java.util.Locale;


/*
 *  Categoría de un gasto (alimentación, transporte...).
 *  
 *  Dos categorías son iguales si tienen el mismo nombre sin distinguir mayúsculas ("Comida" = "comida").
 *  Las tildes sí cuentan.
 */
public final class Categoria {
	
	private static final List<String> NOMBRES_PREDEFINIDOS = List.of(
			"Alimentación", "Transporte", "Entretenimiento", "Vivienda", "Salud", "Educación", "Otros");
	
	private final String nombre;
	private final boolean predefinida;
	
	/* Categoría creada por el usuario. */
	public Categoria(String nombre) {
		this(nombre, false);
	}
	
	public Categoria(String nombre, boolean predefinida) {
		/* Precondición: una categoría sin nombre no tiene sentido. */
		if (nombre == null || nombre.isBlank()) {
			throw new DatoInvalidoException("categoría", "El nombre de la categoría no puede estar vacío.");	
		}
		
		this.nombre = nombre.strip();
		this.predefinida = predefinida;
	}

	/* Las categorías que trae la aplicación desde el primer arranque (HU-05). */
	public static List<Categoria> getPredefinidas() {
		return NOMBRES_PREDEFINIDOS.stream()
								   .map(n -> new Categoria(n, true))
								   .toList();
	}

	public String getNombre() {
		return nombre;
	}

	public boolean isPredefinida() {
		return predefinida;
	}
	
	/* 
	 *  Clave de identidad: dos categorías con la misma clave son la misma (el nombre en minúsculas).
	 *  La usan equals, hashCode y el repositorio, así la regla "ignorar mayúsculas" está en un solo sitio.
	 *  'predefinida' no cuenta: si el usuario intenta crear "otros", debe chocar con la predefinida "Otros" (HU-04).
	 */
	public String getClave() {
		return nombre.toLowerCase(Locale.ROOT);
	}
	
	@Override
	public boolean equals(Object o) {
		return this == o || (o instanceof Categoria otra && getClave().equals(otra.getClave()));
	}
	
	@Override
	public int hashCode() {
		return getClave().hashCode();
	}
	
	@Override
	public String toString() {
		return nombre;
	}
}
