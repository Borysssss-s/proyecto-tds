package tds.gastos.vista;

import java.time.LocalDate;
import java.util.function.Function;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.util.StringConverter;
import tds.gastos.negocio.modelo.DatoInvalidoException;
import tds.gastos.negocio.modelo.Formato;

/** Ayudas para configurar igual los campos y las tablas de todas las ventanas. */
final class Campos {

    private Campos() {
    }

    /**
     * La columna guarda el valor y solo lo convierte en texto al pintarlo. Así, al pulsar la cabecera,
     * las fechas y los importes se ordenan bien.
     */
    static <S, T> void columna(TableColumn<S, T> columna, Function<S, T> valor, Function<T, String> comoTexto) {
        columna.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(valor.apply(fila.getValue())));
        columna.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean vacia) {
                super.updateItem(item, vacia);
                setText(vacia || item == null ? null : comoTexto.apply(item));
            }
        });
    }

    /**
     * El campo de fecha acepta y muestra día/mes/año. Una fecha mal escrita lo deja vacío; si no,
     * JavaFX volvería a poner la fecha anterior y se guardaría una que el usuario no ha escrito.
     */
    static void fecha(DatePicker campo) {
        campo.setPromptText("dd/mm/aaaa");
        campo.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate fecha) {
                return fecha == null ? "" : Formato.fecha(fecha);
            }

            @Override
            public LocalDate fromString(String texto) {
                try {
                    return Formato.leerFecha(texto);
                } catch (DatoInvalidoException e) {
                    return null;
                }
            }
        });
    }

    /**
     * Al quitar el valor de un desplegable, JavaFX lo deja en blanco. Así vuelve a mostrar su texto
     * de ayuda ("Elige una").
     */
    static <T> void desplegable(ComboBox<T> campo) {
        campo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean vacia) {
                super.updateItem(item, vacia);
                setText(vacia || item == null ? campo.getPromptText() : item.toString());
            }
        });
    }

    /**
     * La fecha escrita en el campo, aunque todavía no se haya salido de él.
     *
     * @throws DatoInvalidoException si está vacío o no es una fecha
     */
    static LocalDate leerFecha(DatePicker campo) {
        return Formato.leerFecha(campo.getEditor().getText());
    }
}
