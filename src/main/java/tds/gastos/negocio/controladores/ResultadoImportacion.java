package tds.gastos.negocio.controladores;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Resumen de una importación: cuántos gastos se han guardado y qué líneas se han saltado (HU-23). */
public class ResultadoImportacion {

    private int personales;
    private int compartidos;
    private final List<String> avisos = new ArrayList<>();

    void contarPersonal() {
        personales++;
    }

    void contarCompartido() {
        compartidos++;
    }

    void avisar(int linea, String motivo) {
        avisos.add("Línea " + linea + ": " + motivo);
    }

    public int getPersonales() {
        return personales;
    }

    public int getCompartidos() {
        return compartidos;
    }

    /** Una frase por cada línea que se ha saltado. */
    public List<String> getAvisos() {
        return Collections.unmodifiableList(avisos);
    }
}
