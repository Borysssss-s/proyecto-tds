package tds.gastos.adapters.importacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ImportadorCSVBancoTest {

    @TempDir
    Path carpeta;

    private Path fichero(String... lineas) throws IOException {
        Path f = carpeta.resolve("gastos.csv");
        Files.write(f, List.of(lineas), StandardCharsets.UTF_8);
        return f;
    }

    @Test
    void importaUnFicheroCorrecto() throws Exception {
        Path f = fichero(ImportadorCSVBanco.CABECERA,
                "3/2/2022 10:11,Personal,con tarjeta,Comida,Desayuno,Me,4.50,EUR",
                "",
                "12/25/2022 21:05,Compartida 1,efectivo,Ocio,\"Cena, copas y taxi\",Ana,30.00,EUR");

        Importador importador = FactoriaImportadores.getImportador(f);
        assertInstanceOf(ImportadorCSVBanco.class, importador);
        List<GastoImportado> gastos = importador.importar(f);

        assertEquals(2, gastos.size());
        GastoImportado primero = gastos.get(0);
        assertEquals(LocalDateTime.of(2022, 3, 2, 10, 11), primero.fecha());
        assertEquals("Comida", primero.categoria(), "la categoría sale de Subcategory");
        assertEquals("Desayuno (con tarjeta)", primero.descripcion(), "la forma de pago va a la descripción");
        assertEquals(new BigDecimal("4.50"), primero.importe());
        assertTrue(primero.esPersonal());
        assertEquals(2, primero.linea());

        GastoImportado segundo = gastos.get(1);
        assertFalse(segundo.esPersonal());
        assertEquals("Ana", segundo.pagador());
        assertEquals("Cena, copas y taxi (efectivo)", segundo.descripcion());
    }

    @Test
    void siHayLineasMalasNoImportaNadaYDiceCuales() throws Exception {
        Path f = fichero(ImportadorCSVBanco.CABECERA,
                "3/2/2022 10:11,Personal,con tarjeta,Comida,Bien,Me,4.50,EUR",
                "fecha mala,Personal,con tarjeta,Comida,Mal,Me,4.50,EUR",
                "3/2/2022 10:11,Personal,con tarjeta,Comida,Mal,Me,-3,EUR",
                "3/2/2022 10:11,Personal,faltan columnas");

        ErrorImportacion error = assertThrows(ErrorImportacion.class, () -> new ImportadorCSVBanco().importar(f));

        assertEquals(3, error.getErrores().size());
        assertTrue(error.getErrores().get(0).startsWith("Línea 3"));
        assertTrue(error.getErrores().get(1).startsWith("Línea 4"));
        assertTrue(error.getErrores().get(2).startsWith("Línea 5"));
    }

    @Test
    void unFormatoDesconocidoNoTieneImportador() throws Exception {
        Path f = fichero("fecha;importe;concepto", "01/12/2026;3,50;café");
        assertThrows(ErrorImportacion.class, () -> FactoriaImportadores.getImportador(f));
    }

    @Test
    void unFicheroVacioNoTieneImportador() throws Exception {
        Path f = carpeta.resolve("vacio.csv");
        Files.createFile(f);
        assertThrows(ErrorImportacion.class, () -> FactoriaImportadores.getImportador(f));
    }
}
