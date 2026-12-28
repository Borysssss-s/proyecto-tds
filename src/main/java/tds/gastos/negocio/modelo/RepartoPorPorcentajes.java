package tds.gastos.negocio.modelo;

import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Reparto en el que cada persona asume un porcentaje del gasto.
 * Los porcentajes tienen que sumar exactamente 100.
 */
public class RepartoPorPorcentajes implements PoliticaReparto {

    private static final String CAMPO = "porcentajes";
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private final Map<Persona, BigDecimal> porcentajes;

    /** @throws DatoInvalidoException si alguno no está entre 0 y 100, o si no suman 100 */
    public RepartoPorPorcentajes(Map<Persona, BigDecimal> porcentajes) {
        checkNotNull(porcentajes, "porcentajes");
        if (porcentajes.values().stream().anyMatch(p -> p.signum() < 0 || p.compareTo(CIEN) > 0)) {
            throw new DatoInvalidoException(CAMPO, "Cada porcentaje debe estar entre 0 y 100");
        }
        BigDecimal suma = porcentajes.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (suma.compareTo(CIEN) != 0) {
            throw new DatoInvalidoException(CAMPO,
                    "Los porcentajes deben sumar 100 y suman " + Formato.numero(suma));
        }
        this.porcentajes = Map.copyOf(porcentajes);
    }

    public BigDecimal getPorcentaje(Persona persona) {
        return porcentajes.getOrDefault(persona, BigDecimal.ZERO);
    }

    @Override
    public BigDecimal getParte(Persona persona, BigDecimal importe, List<Persona> personas) {
        return importe.multiply(getPorcentaje(persona)).divide(CIEN, PRECISION);
    }

    /** Las personas de los porcentajes tienen que ser justo las de la cuenta. */
    @Override
    public void comprobar(List<Persona> personas) {
        if (!porcentajes.keySet().equals(Set.copyOf(personas))) {
            throw new DatoInvalidoException(CAMPO, "Los porcentajes no corresponden a las personas de la cuenta");
        }
    }

    @Override
    public String describir(List<Persona> personas) {
        return personas.stream()
                .map(p -> p + " " + Formato.numero(getPorcentaje(p)) + " %")
                .collect(Collectors.joining(", ", "Por porcentajes: ", ""));
    }
}
