package tds.gastos.negocio.controladores;

import static com.google.common.base.Preconditions.checkNotNull;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import tds.gastos.adapters.importacion.ErrorImportacion;
import tds.gastos.adapters.importacion.FactoriaImportadores;
import tds.gastos.adapters.importacion.GastoImportado;
import tds.gastos.adapters.repository.Transaccion;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.Persona;

/**
 * Controlador de la importación de gastos de ficheros externos (HU-23).
 *
 * No sabe de formatos: le pide a la factoría un importador y recibe {@link GastoImportado}. Tampoco
 * repite reglas: guarda los gastos con los otros controladores, como si los registrara el usuario.
 */
public class ControladorImportacion {

    private final ControladorGastos controladorGastos;
    private final ControladorCuentas controladorCuentas;
    private final Transaccion transaccion;

    public ControladorImportacion(ControladorGastos controladorGastos, ControladorCuentas controladorCuentas,
            Transaccion transaccion) {
        this.controladorGastos = checkNotNull(controladorGastos);
        this.controladorCuentas = checkNotNull(controladorCuentas);
        this.transaccion = checkNotNull(transaccion);
    }

    /**
     * Importa el fichero entero o nada. Las líneas de una cuenta compartida que no existe, o cuyo
     * pagador no es de la cuenta, se saltan y se avisa de ellas.
     *
     * @throws ErrorImportacion si el formato no está soportado o hay líneas mal formadas
     * @throws IOException      si el fichero no se puede leer
     */
    public ResultadoImportacion importar(Path fichero) throws IOException, ErrorImportacion {
        List<GastoImportado> gastos = FactoriaImportadores.getImportador(fichero).importar(fichero);
        ResultadoImportacion resultado = new ResultadoImportacion();
        transaccion.ejecutarTodoONada(() -> gastos.forEach(gasto -> guardar(gasto, resultado)));
        return resultado;
    }

    private void guardar(GastoImportado gasto, ResultadoImportacion resultado) {
        if (gasto.esPersonal()) {
            Categoria categoria = controladorGastos.obtenerCategoria(gasto.categoria());
            controladorGastos.registrarGasto(gasto.importe(), gasto.fecha().toLocalDate(), categoria,
                    gasto.descripcion());
            resultado.contarPersonal();
            return;
        }

        Optional<CuentaCompartida> cuenta = controladorCuentas.buscarCuenta(gasto.cuenta());
        Persona pagador = new Persona(gasto.pagador());
        if (cuenta.isEmpty()) {
            resultado.avisar(gasto.linea(), "no existe la cuenta \"" + gasto.cuenta() + "\"");
        } else if (!cuenta.get().getPersonas().contains(pagador)) {
            resultado.avisar(gasto.linea(), pagador + " no es de la cuenta \"" + gasto.cuenta() + "\"");
        } else {
            Categoria categoria = controladorGastos.obtenerCategoria(gasto.categoria());
            controladorCuentas.registrarGasto(cuenta.get().getId(), gasto.importe(), gasto.fecha().toLocalDate(),
                    categoria, gasto.descripcion(), pagador);
            resultado.contarCompartido();
        }
    }
}
