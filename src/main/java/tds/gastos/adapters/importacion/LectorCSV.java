package tds.gastos.adapters.importacion;

import java.util.ArrayList;
import java.util.List;

/**
 * Separa una línea CSV en campos. Admite campos entre comillas con comas dentro
 * ("Cena, copas y taxi") y comillas dobladas para una comilla literal ("").
 */
final class LectorCSV {

    private LectorCSV() {
    }

    static List<String> separar(String linea) {
        List<String> campos = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (c == '"') {
                if (entreComillas && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                    actual.append('"');
                    i++;
                } else {
                    entreComillas = !entreComillas;
                }
            } else if (c == ',' && !entreComillas) {
                campos.add(actual.toString().strip());
                actual.setLength(0);
            } else {
                actual.append(c);
            }
        }
        if (entreComillas) {
            throw new IllegalArgumentException("hay unas comillas sin cerrar");
        }
        campos.add(actual.toString().strip());
        return campos;
    }
}
