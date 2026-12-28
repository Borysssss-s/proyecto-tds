package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.adapters.repository.CategoriaRepository;
import tds.gastos.negocio.modelo.Categoria;

class CategoriaRepositorySQLiteImplTest extends CategoriaRepositoryTest {
	
	@TempDir
	Path carpeta;
	
	@Override
	protected CategoriaRepository crearRepositorio() {
		return new CategoriaRepositorySQLiteImpl(new BaseDatosSQLite(carpeta.resolve("prueba.db")));
	}
	
	@Test
	void losDatosSobrevivenAReabrirLaBaseDeDatos() {
		repositorio.addCategoria(new Categoria("Comida"));
		
		CategoriaRepository otraVez = new CategoriaRepositorySQLiteImpl(new BaseDatosSQLite(carpeta.resolve("prueba.db")));
		
		assertEquals(List.of(new Categoria("Comida")), otraVez.getCategorias());
	}
}
