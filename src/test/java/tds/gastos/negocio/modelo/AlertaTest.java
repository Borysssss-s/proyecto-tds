package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class AlertaTest {

    private final Categoria videojuegos = new Categoria("Videojuegos");
    private final Categoria comida = new Categoria("Comida");
    private final List<Gasto> gastos = new ArrayList<>();

    /** Registra el gasto y devuelve lo que diga la alerta, como hará el controlador. */
    private Optional<Notificacion> registrar(Alerta alerta, String importe, LocalDate fecha, Categoria categoria) {
        Gasto nuevo = new Gasto(new BigDecimal(importe), fecha, categoria, "");
        gastos.add(nuevo);
        return alerta.comprobar(gastos, nuevo);
    }

    @Test
    void avisaSoloAlCruzarElLimiteUnaVezPorPeriodo() {
        Alerta alerta = new Alerta(new BigDecimal("500"), new PeriodoSemanal(), null);
        LocalDate martes = LocalDate.of(2026, 12, 1);

        assertTrue(registrar(alerta, "300", martes, comida).isEmpty());
        assertTrue(registrar(alerta, "200", martes, comida).isEmpty(), "500 justos no supera el límite");
        assertTrue(registrar(alerta, "10", martes.plusDays(1), comida).isPresent(), "510 lo supera");
        assertTrue(registrar(alerta, "50", martes.plusDays(2), comida).isEmpty(), "ya avisó esta semana");
    }

    @Test
    void laSemanaSiguienteEmpiezaDeCero() {
        Alerta alerta = new Alerta(new BigDecimal("100"), new PeriodoSemanal(), null);
        LocalDate domingo = LocalDate.of(2026, 12, 6);

        assertTrue(registrar(alerta, "90", domingo, comida).isEmpty());
        assertTrue(registrar(alerta, "90", domingo.plusDays(1), comida).isEmpty(), "el lunes es otra semana");
    }

    @Test
    void unaAlertaDeCategoriaIgnoraLasDemas() {
        Alerta alerta = new Alerta(new BigDecimal("100"), new PeriodoMensual(), videojuegos);
        LocalDate dia = LocalDate.of(2026, 12, 10);

        assertTrue(registrar(alerta, "500", dia, comida).isEmpty());
        assertTrue(registrar(alerta, "60", dia, videojuegos).isEmpty());
        Optional<Notificacion> aviso = registrar(alerta, "60", dia.plusDays(5), videojuegos);

        assertTrue(aviso.isPresent());
        assertTrue(aviso.get().getMensaje().contains("Videojuegos"));
        assertTrue(aviso.get().getMensaje().contains("120.00"));
        assertFalse(aviso.get().isLeida());
    }

    @Test
    void losPeriodosCalculanBienSusLimites() {
        LocalDate miercoles = LocalDate.of(2026, 12, 2);
        PeriodoAlerta semana = new PeriodoSemanal();
        PeriodoAlerta mes = new PeriodoMensual();

        assertEquals(LocalDate.of(2026, 11, 30), semana.inicio(miercoles));
        assertEquals(LocalDate.of(2026, 12, 6), semana.fin(miercoles));
        assertEquals(LocalDate.of(2026, 12, 1), mes.inicio(miercoles));
        assertEquals(LocalDate.of(2026, 12, 31), mes.fin(miercoles));
        assertEquals(LocalDate.of(2028, 2, 29), mes.fin(LocalDate.of(2028, 2, 10)), "año bisiesto");
    }

    @Test
    void elLimiteDebeSerPositivo() {
        assertThrows(IllegalArgumentException.class,
                () -> new Alerta(BigDecimal.ZERO, new PeriodoMensual(), null));
    }
}
