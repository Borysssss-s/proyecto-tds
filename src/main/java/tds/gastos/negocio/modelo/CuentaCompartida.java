package tds.gastos.negocio.modelo;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Cuenta de gasto compartida entre varias personas.
 *
 * <ul>
 *   <li>La lista de personas se fija al crearla y no se puede cambiar.</li>
 *   <li>El saldo no se guarda: se calcula con los gastos. El saldo de una persona es lo que
 *       ha pagado menos su parte de todos los gastos, así que nunca se desincroniza.</li>
 *   <li>Cómo se reparte cada gasto lo decide su {@link PoliticaReparto} (Estrategia).</li>
 * </ul>
 *
 * Invariante: los saldos siempre suman exactamente 0.
 */
public class CuentaCompartida {

    /** Valor del id de una cuenta que todavía no se ha guardado. */
    public static final long SIN_GUARDAR = 0;

    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2);
    private static final BigDecimal UN_CENTIMO = new BigDecimal("0.01");

    private final long id;
    private final String nombre;
    private final List<Persona> personas;
    private final PoliticaReparto reparto;
    private final List<GastoCompartido> gastos = new ArrayList<>();

    /** Cuenta nueva, todavía sin id y sin gastos. */
    public CuentaCompartida(String nombre, List<Persona> personas, PoliticaReparto reparto) {
        this(SIN_GUARDAR, nombre, personas, reparto);
    }

    /**
     * @throws DatoInvalidoException si el nombre está vacío, hay menos de dos personas, alguna está
     *                               repetida o el reparto no sirve para esas personas
     */
    public CuentaCompartida(long id, String nombre, List<Persona> personas, PoliticaReparto reparto) {
        checkArgument(id >= 0, "El id no puede ser negativo: %s", id);
        checkNotNull(personas, "personas");
        if (nombre == null || nombre.isBlank()) {
            throw new DatoInvalidoException("nombre", "El nombre de la cuenta no puede estar vacío");
        }
        if (personas.size() < 2) {
            throw new DatoInvalidoException("personas", "Una cuenta compartida necesita al menos dos personas");
        }
        if (new HashSet<>(personas).size() != personas.size()) {
            throw new DatoInvalidoException("personas", "Hay personas repetidas en la cuenta");
        }
        this.reparto = checkNotNull(reparto, "reparto");
        reparto.comprobar(personas);
        this.id = id;
        this.nombre = nombre.strip();
        this.personas = List.copyOf(personas);
    }

    /** La misma cuenta con el id que le ha asignado el repositorio al guardarla. */
    public CuentaCompartida conId(long nuevoId) {
        CuentaCompartida copia = new CuentaCompartida(nuevoId, nombre, personas, reparto);
        copia.gastos.addAll(gastos);
        return copia;
    }

    /**
     * Añade un gasto a la cuenta.
     *
     * @throws DatoInvalidoException si quien lo paga no es de la cuenta (HU-21)
     */
    public void registrarGasto(GastoCompartido gasto) {
        checkNotNull(gasto, "gasto");
        comprobarPagador(gasto);
        gastos.add(gasto);
    }

    /** @throws DatoInvalidoException si quien paga el gasto no es de la cuenta */
    public void comprobarPagador(GastoCompartido gasto) {
        if (!personas.contains(gasto.getPagador())) {
            throw new DatoInvalidoException("pagador", gasto.getPagador() + " no pertenece a la cuenta " + nombre);
        }
    }

    /**
     * Saldo de una persona: positivo si le deben dinero, negativo si lo debe.
     * Precondición: la persona es de la cuenta.
     */
    public BigDecimal getSaldo(Persona persona) {
        checkArgument(personas.contains(persona), "%s no pertenece a la cuenta %s", persona, nombre);
        return gastos.stream()
                .map(g -> loQuePago(persona, g).subtract(repartir(g.getImporte()).get(persona)))
                .reduce(CERO, BigDecimal::add);
    }

    /** Saldo de cada persona, en el orden en que se indicaron al crear la cuenta. */
    public Map<Persona, BigDecimal> getSaldos() {
        return personas.stream()
                .collect(Collectors.toMap(Function.identity(), this::getSaldo, (a, b) -> a, LinkedHashMap::new));
    }

    public BigDecimal getTotal() {
        return gastos.stream().map(GastoCompartido::getImporte).reduce(CERO, BigDecimal::add);
    }

    private static BigDecimal loQuePago(Persona persona, GastoCompartido gasto) {
        return gasto.pagadoPor(persona) ? gasto.getImporte() : CERO;
    }

    /**
     * Parte de cada persona en céntimos. Primero se redondea hacia abajo y los céntimos que sobran van,
     * de uno en uno, a quienes más han perdido al redondear. Así las partes suman justo el importe:
     * 10 € entre tres son 3,34, 3,33 y 3,33.
     */
    private Map<Persona, BigDecimal> repartir(BigDecimal importe) {
        Map<Persona, BigDecimal> partes = new HashMap<>();
        Map<Persona, BigDecimal> perdido = new HashMap<>();
        for (Persona persona : personas) {
            BigDecimal exacta = reparto.getParte(persona, importe, personas);
            BigDecimal redondeada = exacta.setScale(2, RoundingMode.DOWN);
            partes.put(persona, redondeada);
            perdido.put(persona, exacta.subtract(redondeada));
        }

        BigDecimal repartido = partes.values().stream().reduce(CERO, BigDecimal::add);
        int centimosSueltos = importe.subtract(repartido).movePointRight(2).intValueExact();
        personas.stream()
                .sorted(Comparator.comparing((Persona p) -> perdido.get(p)).reversed())
                .limit(centimosSueltos)
                .forEach(p -> partes.merge(p, UN_CENTIMO, BigDecimal::add));
        return partes;
    }

    public long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public List<Persona> getPersonas() {
        return personas;
    }

    public PoliticaReparto getReparto() {
        return reparto;
    }

    public List<GastoCompartido> getGastos() {
        return Collections.unmodifiableList(gastos);
    }

    @Override
    public String toString() {
        return nombre;
    }
}
