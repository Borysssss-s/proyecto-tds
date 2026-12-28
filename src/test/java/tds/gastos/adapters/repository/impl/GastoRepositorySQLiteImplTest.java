package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.adapters.repository.GastoRepository;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Gasto;

/*
 *  Cada prueba usa una base de datos nueva en una carpeta temporal que se borra al terminar.
 */
class GastoRepositorySQLiteImplTest extends GastoRepositoryTest {
	
	@TempDir
	Path carpeta;
	
	@Override
	protected GastoRepository crearRepositorio() {
		BaseDatosSQLite baseDatos = new BaseDatosSQLite(carpeta.resolve("prueba.db"));
		
		new CategoriaRepositorySQLiteImpl(baseDatos).addCategoria(comida);
		return new GastoRepositorySQLiteImpl(baseDatos);
	}
	
	@Test
	void unGastoConCategoriaSinGuardarFalla() {
		Gasto conCategoriaInventada = new Gasto(new BigDecimal("5"), HOY, new Categoria("Inventada"), "");
		
		assertThrows(ErrorPersistenciaException.class, () -> repositorio.addGasto(conCategoriaInventada));
	}
	
	@Test
	void losDatosSobrevivenAReabrirLaBaseDeDatos() {
		Gasto guardado = repositorio.addGasto(nuevo("10", "pizza"));
		
		GastoRepository otraVez = new GastoRepositorySQLiteImpl(new BaseDatosSQLite(carpeta.resolve("prueba.db")));
		
		assertEquals("pizza", otraVez.findById(guardado.getId()).orElseThrow().getDescripcion());
	}
}
