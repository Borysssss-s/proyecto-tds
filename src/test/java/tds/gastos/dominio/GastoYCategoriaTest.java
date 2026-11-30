package tds.gastos.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class GastoYCategoriaTest {

    private final Categoria comida = Categoria.crear("Comida");
    private final LocalDate hoy = LocalDate.of(2026, 12, 1);

    @Test
    void lasCategoriasSeComparanSinMayusculas() {
        assertEquals(Categoria.crear("comida"), comida);
        assertEquals(Categoria.crear("  COMIDA "), comida);
        assertNotEquals(Categoria.crear("Ocio"), comida);
    }

    @Test
    void hayCategoriasPredefinidas() {
        assertTrue(Categoria.predefinidas().contains(Categoria.crear("Transporte")));
        assertTrue(Categoria.predefinidas().stream().allMatch(Categoria::isPredefinida));
    }

    @Test
    void unaCategoriaNecesitaNombre() {
        assertThrows(IllegalArgumentException.class, () -> Categoria.crear("   "));
    }

    @Test
    void elImporteSeGuardaConDosDecimales() {
        Gasto gasto = new Gasto(new BigDecimal("4.5"), hoy, comida, null);
        assertEquals(new BigDecimal("4.50"), gasto.getImporte());
        assertEquals("", gasto.getDescripcion());
    }

    @Test
    void unImporteNoPositivoSeRechazaAlCrearYAlModificar() {
        assertThrows(IllegalArgumentException.class, () -> new Gasto(BigDecimal.ZERO, hoy, comida, ""));
        Gasto gasto = new Gasto(BigDecimal.TEN, hoy, comida, "");
        assertThrows(IllegalArgumentException.class, () -> gasto.setImporte(new BigDecimal("-1")));
        assertEquals(new BigDecimal("10.00"), gasto.getImporte(), "el gasto no cambia si el dato es malo");
    }

    @Test
    void faltanDatosObligatorios() {
        assertThrows(NullPointerException.class, () -> new Gasto(BigDecimal.TEN, null, comida, ""));
        assertThrows(NullPointerException.class, () -> new Gasto(BigDecimal.TEN, hoy, null, ""));
    }

    @Test
    void elIdentificadorSoloSeAsignaUnaVez() {
        Gasto gasto = new Gasto(BigDecimal.TEN, hoy, comida, "");
        gasto.setId(7);
        assertThrows(IllegalStateException.class, () -> gasto.setId(8));
    }
}
