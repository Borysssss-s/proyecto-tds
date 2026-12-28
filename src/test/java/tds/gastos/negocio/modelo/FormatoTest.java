package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class FormatoTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"12|12", "12,5|12.5", "12.50|12.50", " 3,99 € |3.99", "1.500|1500", "1.500,25|1500.25"})
    void leeImportesConComaYConPunto(String texto, BigDecimal esperado) {
        assertEquals(esperado, Formato.leerImporte(texto));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "doce", "1,2,3", "12,345", "1e5", "1.50.0"})
    void rechazaLoQueNoEsUnImporte(String texto) {
        assertEquals("importe",
                assertThrows(DatoInvalidoException.class, () -> Formato.leerImporte(texto)).getCampo());
    }

    @Test
    void escribeLosImportesALaEspanola() {
        assertEquals("1.234,50 €", Formato.euros(new BigDecimal("1234.5")));
        assertEquals("-10,00 €", Formato.euros(new BigDecimal("-10")));
        assertEquals("33,5", Formato.numero(new BigDecimal("33.50")));
        assertEquals("100", Formato.numero(new BigDecimal("100.00")));
    }

    @Test
    void leeLasFechasComoDiaMesAno() {
        assertEquals(LocalDate.of(2026, 12, 3), Formato.leerFecha("03/12/2026"));
        assertEquals(LocalDate.of(2026, 12, 3), Formato.leerFecha("3/12/2026"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "31/02/2026", "2026-12-03", "12/28/2026", "ayer"})
    void rechazaLasFechasQueNoExisten(String texto) {
        assertEquals("fecha", assertThrows(DatoInvalidoException.class, () -> Formato.leerFecha(texto)).getCampo());
    }

    @Test
    void leePorcentajes() {
        assertEquals(new BigDecimal("33.5"), Formato.leerPorcentaje("33,5 %"));
        assertEquals("porcentajes",
                assertThrows(DatoInvalidoException.class, () -> Formato.leerPorcentaje("")).getCampo());
    }
}
