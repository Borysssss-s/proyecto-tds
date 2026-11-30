package tds.gastos.dominio;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Categoría de gasto. Puede venir con la aplicación (predefinida) o crearla el usuario.
 *
 * Dos categorías son iguales si tienen el mismo nombre, sin distinguir mayúsculas
 * ("Comida" y "comida" son la misma categoría).
 */
public final class Categoria {

    private static final List<String> NOMBRES_PREDEFINIDOS =
            List.of("Alimentación", "Transporte", "Entretenimiento", "Hogar", "Salud", "Otros");

    private final String nombre;
    private final boolean predefinida;

    private Categoria(String nombre, boolean predefinida) {
        Objects.requireNonNull(nombre, "El nombre de la categoría no puede ser nulo");
        if (nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la categoría no puede estar vacío");
        }
        this.nombre = nombre.strip();
        this.predefinida = predefinida;
    }

    /** Crea una categoría definida por el usuario. */
    public static Categoria crear(String nombre) {
        return new Categoria(nombre, false);
    }

    /** Las categorías que trae la aplicación en el primer arranque (HU-05). */
    public static List<Categoria> predefinidas() {
        return NOMBRES_PREDEFINIDOS.stream()
                .map(n -> new Categoria(n, true))
                .toList();
    }

    /** Solo para reconstruir categorías guardadas en la base de datos. */
    public static Categoria reconstruir(String nombre, boolean predefinida) {
        return new Categoria(nombre, predefinida);
    }

    public String getNombre() {
        return nombre;
    }

    public boolean isPredefinida() {
        return predefinida;
    }

    private String clave() {
        return nombre.toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Categoria otra && clave().equals(otra.clave());
    }

    @Override
    public int hashCode() {
        return clave().hashCode();
    }

    @Override
    public String toString() {
        return nombre;
    }
}
