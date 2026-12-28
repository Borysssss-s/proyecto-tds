package tds.gastos.negocio.modelo;

import java.math.BigDecimal;
import java.util.List;

/** Reparto por defecto: cada persona paga la misma parte. */
public class RepartoEquitativo implements PoliticaReparto {

    @Override
    public BigDecimal getParte(Persona persona, BigDecimal importe, List<Persona> personas) {
        return importe.divide(BigDecimal.valueOf(personas.size()), PRECISION);
    }

    @Override
    public String describir(List<Persona> personas) {
        return "A partes iguales";
    }
}
