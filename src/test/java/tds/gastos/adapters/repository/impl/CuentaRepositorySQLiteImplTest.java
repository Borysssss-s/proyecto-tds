package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.adapters.repository.CuentaRepository;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Persona;

class CuentaRepositorySQLiteImplTest extends CuentaRepositoryTest {

    @TempDir
    Path carpeta;

    private BaseDatosSQLite baseDatos;

    @Override
    protected CuentaRepository crearRepositorio() {
        baseDatos = new BaseDatosSQLite(carpeta.resolve("prueba.db"));
        new CategoriaRepositorySQLiteImpl(baseDatos).addCategoria(comida);
        return new CuentaRepositorySQLiteImpl(baseDatos);
    }

    @Test
    void lasCuentasSobrevivenAReabrirLaBaseDeDatos() {
        long id = repositorio.addCuenta(equitativa("Piso")).getId();
        repositorio.addGasto(id, gasto("30", raquel));

        CuentaRepository otraVez = new CuentaRepositorySQLiteImpl(new BaseDatosSQLite(carpeta.resolve("prueba.db")));

        assertEquals(1, otraVez.findById(id).orElseThrow().getGastos().size());
    }

    @Test
    void laBaseDeDatosRechazaUnPagadorQueNoEsDeLaCuenta() {
        long id = repositorio.addCuenta(equitativa("Piso")).getId();

        assertThrows(ErrorPersistenciaException.class, () -> repositorio.addGasto(id, gasto("5", new Persona("Ana"))));
    }

    @Test
    void siUnaCuentaNoSePuedeGuardarNoQuedaAMedias() {
        repositorio.addCuenta(equitativa("Piso"));

        assertThrows(ErrorPersistenciaException.class, () -> repositorio.addCuenta(equitativa("PISO")));
        assertEquals(1, repositorio.getCuentas().size());
    }

    @Test
    void siFallaUnaOperacionDeLaTransaccionSeDeshacenTodas() {
        assertThrows(IllegalStateException.class, () -> baseDatos.ejecutarTodoONada(() -> {
            long id = repositorio.addCuenta(equitativa("Piso")).getId();
            repositorio.addGasto(id, gasto("30", raquel));
            new CategoriaRepositorySQLiteImpl(baseDatos).addCategoria(new Categoria("Nueva"));
            throw new IllegalStateException("fallo a mitad");
        }));

        assertTrue(repositorio.getCuentas().isEmpty());
        assertEquals(1, new CategoriaRepositorySQLiteImpl(baseDatos).getCategorias().size());

        // Después del fallo la base de datos sigue funcionando
        repositorio.addCuenta(equitativa("Piso"));
        assertEquals(1, repositorio.getCuentas().size());
    }
}
