package tds.gastos.adapters.repository;

/**
 * Agrupa varias operaciones de los repositorios para que se guarden todas o ninguna.
 * La usa la importación: si falla una línea, no queda nada a medias (HU-23).
 */
@FunctionalInterface
public interface Transaccion {

    /** Ejecuta las operaciones. Si alguna lanza una excepción, deshace lo guardado y la vuelve a lanzar. */
    void ejecutarTodoONada(Runnable operaciones);
}
