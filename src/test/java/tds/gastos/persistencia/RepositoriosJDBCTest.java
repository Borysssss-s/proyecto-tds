package tds.gastos.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.dominio.Alerta;
import tds.gastos.dominio.Categoria;
import tds.gastos.dominio.Notificacion;
import tds.gastos.dominio.PeriodoMensual;
import tds.gastos.dominio.PeriodoSemanal;

class RepositoriosJDBCTest {

    @TempDir
    Path carpeta;

    private BaseDatos bd;

    @BeforeEach
    void crearBaseDatos() {
        bd = new BaseDatos(carpeta.resolve("prueba.db"));
    }

    @Test
    void lasAlertasSeGuardanYSeLeenIgual() {
        RepositorioAlertas repo = new RepositorioAlertasJDBC(bd);
        Alerta general = new Alerta(new BigDecimal("500"), new PeriodoSemanal(), null);
        Alerta juegos = new Alerta(new BigDecimal("100.5"), new PeriodoMensual(), Categoria.crear("Videojuegos"));
        repo.guardar(general);
        repo.guardar(juegos);

        assertTrue(general.getId() > 0);
        assertTrue(juegos.getId() > general.getId());

        // Un repositorio nuevo sobre el mismo fichero: así se comprueba que sale de la base de datos
        List<Alerta> leidas = new RepositorioAlertasJDBC(bd).getAlertas();
        assertEquals(2, leidas.size());
        assertEquals(new BigDecimal("500.00"), leidas.get(0).getLimite());
        assertEquals("semanal", leidas.get(0).getPeriodo().getNombre());
        assertEquals(Optional.empty(), leidas.get(0).getCategoria());
        assertEquals(new BigDecimal("100.50"), leidas.get(1).getLimite());
        assertEquals("mensual", leidas.get(1).getPeriodo().getNombre());
        assertEquals(Optional.of(Categoria.crear("Videojuegos")), leidas.get(1).getCategoria());
    }

    @Test
    void borrarUnaAlertaNoTocaLasDemas() {
        RepositorioAlertas repo = new RepositorioAlertasJDBC(bd);
        Alerta a = new Alerta(BigDecimal.TEN, new PeriodoSemanal(), null);
        Alerta b = new Alerta(BigDecimal.ONE, new PeriodoMensual(), null);
        repo.guardar(a);
        repo.guardar(b);

        repo.borrar(a);

        List<Alerta> quedan = repo.getAlertas();
        assertEquals(1, quedan.size());
        assertEquals(b.getId(), quedan.get(0).getId());
    }

    @Test
    void lasNotificacionesSalenDeLaMasRecienteALaMasAntigua() {
        RepositorioNotificaciones repo = new RepositorioNotificacionesJDBC(bd);
        Notificacion vieja = new Notificacion(LocalDateTime.of(2026, 11, 2, 9, 0), "vieja");
        Notificacion nueva = new Notificacion(LocalDateTime.of(2026, 12, 1, 18, 30), "nueva");
        repo.guardar(vieja);
        repo.guardar(nueva);

        List<Notificacion> leidas = repo.getNotificaciones();
        assertEquals(List.of("nueva", "vieja"), leidas.stream().map(Notificacion::getMensaje).toList());
        assertEquals(LocalDateTime.of(2026, 12, 1, 18, 30), leidas.get(0).getFecha());
        assertFalse(leidas.get(0).isLeida());
    }

    @Test
    void marcarLeidaQuedaGuardado() {
        RepositorioNotificaciones repo = new RepositorioNotificacionesJDBC(bd);
        Notificacion n = new Notificacion(LocalDateTime.of(2026, 12, 1, 10, 0), "aviso");
        repo.guardar(n);

        n.marcarLeida();
        repo.actualizar(n);

        assertTrue(repo.getNotificaciones().get(0).isLeida());
    }

    @Test
    void lasTablasNoSeBorranAlAbrirOtraVez() {
        new RepositorioAlertasJDBC(bd).guardar(new Alerta(BigDecimal.TEN, new PeriodoSemanal(), null));

        BaseDatos otraVez = new BaseDatos(carpeta.resolve("prueba.db"));

        assertEquals(1, new RepositorioAlertasJDBC(otraVez).getAlertas().size());
    }
}
