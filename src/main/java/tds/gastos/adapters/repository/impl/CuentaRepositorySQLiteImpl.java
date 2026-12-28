package tds.gastos.adapters.repository.impl;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import tds.gastos.adapters.repository.CuentaRepository;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.Persona;
import tds.gastos.negocio.modelo.PoliticaReparto;
import tds.gastos.negocio.modelo.RepartoEquitativo;
import tds.gastos.negocio.modelo.RepartoPorPorcentajes;

/**
 * Cuentas compartidas en SQLite, en tres tablas: la cuenta, sus personas y sus gastos.
 *
 * El reparto se deduce de las personas: si tienen porcentaje, es por porcentajes; si no, a partes iguales.
 * Los saldos no se guardan, porque los calcula {@link CuentaCompartida}.
 */
public class CuentaRepositorySQLiteImpl implements CuentaRepository {

    private static final String INSERTAR_CUENTA = "INSERT INTO cuenta (nombre, clave) VALUES (?, ?)";

    private static final String INSERTAR_PERSONA =
            "INSERT INTO cuenta_persona (cuenta_id, posicion, nombre, porcentaje) VALUES (?, ?, ?, ?)";

    private static final String INSERTAR_GASTO = """
            INSERT INTO gasto_compartido (importe, fecha, categoria_clave, descripcion, pagador, cuenta_id)
            VALUES (?, ?, ?, ?, ?, ?)""";

    private static final String ACTUALIZAR_GASTO = """
            UPDATE gasto_compartido
            SET importe = ?, fecha = ?, categoria_clave = ?, descripcion = ?, pagador = ? WHERE id = ?""";

    private static final String ELIMINAR_GASTO = "DELETE FROM gasto_compartido WHERE id = ?";

    private static final String SELECCIONAR_CUENTAS = "SELECT id, nombre FROM cuenta ORDER BY id";

    private static final String SELECCIONAR_PERSONAS =
            "SELECT nombre, porcentaje FROM cuenta_persona WHERE cuenta_id = ? ORDER BY posicion";

    private static final String SELECCIONAR_GASTOS = """
            SELECT g.id, g.importe, g.fecha, g.descripcion, g.pagador, c.nombre, c.predefinida
            FROM gasto_compartido g JOIN categoria c ON c.clave = g.categoria_clave
            WHERE g.cuenta_id = ? ORDER BY g.id""";

    private final BaseDatosSQLite baseDatos;

    public CuentaRepositorySQLiteImpl(BaseDatosSQLite baseDatos) {
        this.baseDatos = checkNotNull(baseDatos);
    }

    @Override
    public CuentaCompartida addCuenta(CuentaCompartida cuenta) {
        checkNotNull(cuenta, "cuenta");
        long[] id = new long[1];
        // La cuenta y sus personas se guardan juntas o no se guarda nada
        baseDatos.ejecutarTodoONada(() -> id[0] = baseDatos.ejecutar("No se pudo guardar la cuenta", conexion -> {
            long idCuenta = insertarCuenta(conexion, cuenta);
            insertarPersonas(conexion, idCuenta, cuenta);
            return idCuenta;
        }));
        return cuenta.conId(id[0]);
    }

    @Override
    public List<CuentaCompartida> getCuentas() {
        return baseDatos.ejecutar("No se pudieron leer las cuentas", conexion -> {
            try (PreparedStatement sentencia = conexion.prepareStatement(SELECCIONAR_CUENTAS);
                    ResultSet filas = sentencia.executeQuery()) {
                List<CuentaCompartida> cuentas = new ArrayList<>();
                while (filas.next()) {
                    cuentas.add(leerCuenta(conexion, filas.getLong("id"), filas.getString("nombre")));
                }
                return cuentas;
            }
        });
    }

    @Override
    public GastoCompartido addGasto(long idCuenta, GastoCompartido gasto) {
        checkNotNull(gasto, "gasto");
        checkArgument(gasto.getId() == Gasto.SIN_GUARDAR, "El gasto ya está guardado (id %s)", gasto.getId());
        return baseDatos.ejecutar("No se pudo guardar el gasto compartido", conexion -> {
            try (PreparedStatement sentencia =
                    conexion.prepareStatement(INSERTAR_GASTO, Statement.RETURN_GENERATED_KEYS)) {
                rellenarDatos(sentencia, gasto);
                sentencia.setLong(6, idCuenta);
                sentencia.executeUpdate();
                return gasto.conId(BaseDatosSQLite.leerIdGenerado(sentencia));
            }
        });
    }

    @Override
    public boolean updateGasto(GastoCompartido gasto) {
        checkNotNull(gasto, "gasto");
        checkArgument(gasto.getId() != Gasto.SIN_GUARDAR, "No se puede actualizar un gasto que no se ha guardado");
        return baseDatos.ejecutar("No se pudo actualizar el gasto compartido", conexion -> {
            try (PreparedStatement sentencia = conexion.prepareStatement(ACTUALIZAR_GASTO)) {
                rellenarDatos(sentencia, gasto);
                sentencia.setLong(6, gasto.getId());
                return sentencia.executeUpdate() > 0;
            }
        });
    }

    @Override
    public boolean removeGasto(long idGasto) {
        return baseDatos.ejecutar("No se pudo borrar el gasto compartido", conexion -> {
            try (PreparedStatement sentencia = conexion.prepareStatement(ELIMINAR_GASTO)) {
                sentencia.setLong(1, idGasto);
                return sentencia.executeUpdate() > 0;
            }
        });
    }

    private static long insertarCuenta(Connection conexion, CuentaCompartida cuenta) throws SQLException {
        try (PreparedStatement sentencia =
                conexion.prepareStatement(INSERTAR_CUENTA, Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setString(1, cuenta.getNombre());
            sentencia.setString(2, cuenta.getNombre().toLowerCase(Locale.ROOT));
            sentencia.executeUpdate();
            return BaseDatosSQLite.leerIdGenerado(sentencia);
        }
    }

    private static void insertarPersonas(Connection conexion, long idCuenta, CuentaCompartida cuenta)
            throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(INSERTAR_PERSONA)) {
            int posicion = 0;
            for (Persona persona : cuenta.getPersonas()) {
                sentencia.setLong(1, idCuenta);
                sentencia.setInt(2, posicion++);
                sentencia.setString(3, persona.nombre());
                sentencia.setString(4, cuenta.getReparto() instanceof RepartoPorPorcentajes porcentajes
                        ? porcentajes.getPorcentaje(persona).toPlainString() : null);
                sentencia.executeUpdate();
            }
        }
    }

    private static CuentaCompartida leerCuenta(Connection conexion, long id, String nombre) throws SQLException {
        Map<Persona, BigDecimal> porcentajes = new LinkedHashMap<>();
        List<Persona> personas = new ArrayList<>();
        try (PreparedStatement sentencia = conexion.prepareStatement(SELECCIONAR_PERSONAS)) {
            sentencia.setLong(1, id);
            try (ResultSet filas = sentencia.executeQuery()) {
                while (filas.next()) {
                    Persona persona = new Persona(filas.getString("nombre"));
                    personas.add(persona);
                    String porcentaje = filas.getString("porcentaje");
                    if (porcentaje != null) {
                        porcentajes.put(persona, new BigDecimal(porcentaje));
                    }
                }
            }
        }
        PoliticaReparto reparto = porcentajes.isEmpty()
                ? new RepartoEquitativo() : new RepartoPorPorcentajes(porcentajes);
        CuentaCompartida cuenta = new CuentaCompartida(id, nombre, personas, reparto);
        leerGastos(conexion, cuenta);
        return cuenta;
    }

    private static void leerGastos(Connection conexion, CuentaCompartida cuenta) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(SELECCIONAR_GASTOS)) {
            sentencia.setLong(1, cuenta.getId());
            try (ResultSet fila = sentencia.executeQuery()) {
                while (fila.next()) {
                    cuenta.registrarGasto(new GastoCompartido(fila.getLong("id"),
                            new BigDecimal(fila.getString("importe")),
                            LocalDate.parse(fila.getString("fecha")),
                            new Categoria(fila.getString("nombre"), fila.getBoolean("predefinida")),
                            fila.getString("descripcion"),
                            new Persona(fila.getString("pagador"))));
                }
            }
        }
    }

    /** Los datos que se guardan igual al insertar y al actualizar (el sexto parámetro se pone aparte). */
    private static void rellenarDatos(PreparedStatement sentencia, GastoCompartido gasto) throws SQLException {
        sentencia.setString(1, gasto.getImporte().toPlainString());
        sentencia.setString(2, gasto.getFecha().toString());
        sentencia.setString(3, gasto.getCategoria().getClave());
        sentencia.setString(4, gasto.getDescripcion());
        sentencia.setString(5, gasto.getPagador().nombre());
    }
}
