package tds.gastos.vista;

/** Contenido de una pestaña de la ventana principal. */
interface Pestana {

    /** Vuelve a leer los datos. La ventana principal lo llama al entrar en la pestaña y al importar. */
    void refrescar();
}
