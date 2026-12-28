package tds.gastos.adapters.repository.impl;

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

import tds.gastos.adapters.repository.AlertaRepository;
import tds.gastos.adapters.repository.NotificacionRepository;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Notificacion;
import tds.gastos.negocio.modelo.PeriodoMensual;
import tds.gastos.negocio.modelo.PeriodoSemanal;

class AlertasYNotificacionesSQLiteTest {

    @TempDir
    Path carpeta;

    private BaseDatosSQLite bd;

    @BeforeEach
    void crearBaseDatos() {
        bd = new BaseDatosSQLite(carpeta.resolve("prueba.db"));
    }

    @Test
    void lasAlertasSeGuardanYSeLeenIgual() {
        AlertaRepository repo = new AlertaRepositorySQLiteImpl(bd);
        Alerta general = new Alerta(new BigDecimal("500"), new PeriodoSemanal(), null);
        Alerta juegos = new Alerta(new BigDecimal("100.5"), new PeriodoMensual(), new Categoria("Videojuegos"));
        new CategoriaRepositorySQLiteImpl(bd).addCategoria(new Categoria("Videojuegos"));
        repo.addAlerta(general);
        repo.addAlerta(juegos);

        assertTrue(general.getId() > 0);
        assertTrue(juegos.getId() > general.getId());

        // Un repositorio nuevo sobre el mismo fichero: así se comprueba que sale de la base de datos
        List<Alerta> leidas = new AlertaRepositorySQLiteImpl(bd).getAlertas();
        assertEquals(2, leidas.size());
        assertEquals(new BigDecimal("500.00"), leidas.get(0).getLimite());
        assertEquals("semanal", leidas.get(0).getPeriodo().getNombre());
        assertEquals(Optional.empty(), leidas.get(0).getCategoria());
        assertEquals(new BigDecimal("100.50"), leidas.get(1).getLimite());
        assertEquals("mensual", leidas.get(1).getPeriodo().getNombre());
        assertEquals(Optional.of(new Categoria("Videojuegos")), leidas.get(1).getCategoria());
    }

    @Test
    void borrarUnaAlertaNoTocaLasDemas() {
        AlertaRepository repo = new AlertaRepositorySQLiteImpl(bd);
        Alerta a = new Alerta(BigDecimal.TEN, new PeriodoSemanal(), null);
        Alerta b = new Alerta(BigDecimal.ONE, new PeriodoMensual(), null);
        repo.addAlerta(a);
        repo.addAlerta(b);

        repo.removeAlerta(a.getId());

        List<Alerta> quedan = repo.getAlertas();
        assertEquals(1, quedan.size());
        assertEquals(b.getId(), quedan.get(0).getId());
    }

    @Test
    void lasNotificacionesSalenDeLaMasRecienteALaMasAntigua() {
        NotificacionRepository repo = new NotificacionRepositorySQLiteImpl(bd);
        Notificacion vieja = new Notificacion(LocalDateTime.of(2026, 11, 2, 9, 0), "vieja");
        Notificacion nueva = new Notificacion(LocalDateTime.of(2026, 12, 1, 18, 30), "nueva");
        repo.addNotificacion(vieja);
        repo.addNotificacion(nueva);

        List<Notificacion> leidas = repo.getNotificaciones();
        assertEquals(List.of("nueva", "vieja"), leidas.stream().map(Notificacion::getMensaje).toList());
        assertEquals(LocalDateTime.of(2026, 12, 1, 18, 30), leidas.get(0).getFecha());
        assertFalse(leidas.get(0).isLeida());
    }

    @Test
    void marcarLeidaQuedaGuardado() {
        NotificacionRepository repo = new NotificacionRepositorySQLiteImpl(bd);
        Notificacion n = new Notificacion(LocalDateTime.of(2026, 12, 1, 10, 0), "aviso");
        repo.addNotificacion(n);

        n.marcarLeida();
        repo.updateNotificacion(n);

        assertTrue(repo.getNotificaciones().get(0).isLeida());
    }

    @Test
    void lasTablasNoSeBorranAlAbrirOtraVez() {
        new AlertaRepositorySQLiteImpl(bd).addAlerta(new Alerta(BigDecimal.TEN, new PeriodoSemanal(), null));

        BaseDatosSQLite otraVez = new BaseDatosSQLite(carpeta.resolve("prueba.db"));

        assertEquals(1, new AlertaRepositorySQLiteImpl(otraVez).getAlertas().size());
    }
}
