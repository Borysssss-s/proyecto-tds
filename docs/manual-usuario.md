# Manual de usuario

- [Gastos](#gastos)
- [Consulta](#consulta)
- [Cuentas compartidas](#cuentas-compartidas)
- [Alertas y notificaciones](#alertas-y-notificaciones)
- [Importar gastos](#importar-gastos)
- [Línea de comandos](#línea-de-comandos)

La aplicación se abre con `mvnw.cmd javafx:run`. Los datos se guardan solos y siguen ahí la próxima vez.

## Gastos

![Pestaña de gastos](imagenes/gastos.png)

**Registrar.** Rellena el formulario de la izquierda y pulsa **Guardar**. El importe se puede escribir como `12,50` o
`12.50`. La descripción es opcional.

**Crear una categoría.** Pulsa **Nueva...** junto al desplegable y escribe el nombre.

**Modificar.** Elige un gasto de la tabla y pulsa **Modificar**, o haz doble clic en él. Sus datos pasan al formulario.
Cámbialos y pulsa **Guardar**, o **Cancelar** para dejarlo como estaba.

**Borrar.** Elige un gasto y pulsa **Borrar**. La aplicación pide confirmación.

Si un dato está mal, el campo se marca en rojo y el gasto no se guarda:

![Error en el importe](imagenes/gasto-error.png)

## Consulta

Los filtros de la izquierda se aplican a la vez a la tabla, a las gráficas y al calendario. Se pueden combinar: por
ejemplo, `Transporte` en `julio` y `agosto`. Con Ctrl + clic se eligen varios meses o categorías. **Limpiar filtros**
vuelve a mostrarlo todo.

![Consulta en tabla](imagenes/consulta-tabla.png)

| Gráfica de barras | Gráfica circular |
|---|---|
| ![Barras](imagenes/consulta-barras.png) | ![Circular](imagenes/consulta-circular.png) |

El calendario muestra los gastos de cada día y el total del mes. Se cambia de mes con **Anterior** y **Siguiente**.

![Calendario](imagenes/consulta-calendario.png)

## Cuentas compartidas

**Crear una cuenta.** Pulsa **Nueva cuenta...**, escribe el nombre y las personas, y elige cómo se reparten los gastos.
Si es por porcentajes, tienen que sumar 100. Una vez creada, las personas no se pueden cambiar.

![Nueva cuenta](imagenes/nueva-cuenta.png)

**Registrar un gasto.** Elige la cuenta, rellena el formulario de la derecha e indica quién ha pagado.

**Ver los saldos.** Un saldo positivo es dinero que le deben a esa persona. Uno negativo es dinero que debe.

![Cuenta compartida](imagenes/cuentas.png)

Los gastos de las cuentas compartidas no cuentan en la consulta ni en las alertas, que son de los gastos personales.

## Alertas y notificaciones

Escribe un límite, elige si es semanal o mensual y, si quieres, una categoría. Pulsa **Crear alerta**.

![Alertas](imagenes/alertas.png)

Cuando un gasto hace que se supere un límite, sale un aviso:

![Aviso](imagenes/aviso.png)

El aviso queda en el historial, y la pestaña indica cuántos hay sin leer. Al pulsar uno, pasa a leído. Si se borra una
alerta, sus avisos se conservan.

## Importar gastos

En el menú **Archivo > Importar gastos...** elige el fichero de tu banco. Se admite el formato CSV del
[fichero de ejemplo](../src/test/resources/tds-ejemplo-datos-gastos.csv). Las categorías que no existan se crean solas.

![Resultado de la importación](imagenes/importar.png)

Los gastos de una cuenta compartida solo se importan si ya existe una cuenta con ese nombre y esa persona. Si no, se
saltan y se avisa de qué líneas son. Para importar todo el fichero de ejemplo, crea antes estas dos cuentas:

| Cuenta | Personas |
|---|---|
| Compartida 1 | Anthony, Stephani, Mark |
| Compartida 2 | Me, Bob, Greta, Paco, Betty |

Si alguna línea está mal escrita, no se importa ningún gasto y se indica cuáles hay que corregir:

![Error en la importación](imagenes/importar-error.png)

Importar dos veces el mismo fichero duplica sus gastos.

## Línea de comandos

Se abre con `mvnw.cmd -q compile exec:java` y usa los mismos datos que la ventana.

| Comando | Qué hace |
|---|---|
| `registrar <importe> <fecha> <categoría> [descripción]` | Guarda un gasto |
| `modificar <id> <importe> <fecha> <categoría> [descripción]` | Cambia un gasto. Sin descripción, conserva la que tenía |
| `borrar <id>` | Borra un gasto |
| `listar` | Muestra los gastos con su id |
| `categorias` | Muestra las categorías |
| `ayuda` | Muestra los comandos |
| `salir` | Termina |

La fecha se escribe como `28/12/2026`, o `hoy`. Si la categoría tiene espacios, va entre comillas.

```
> registrar 12,50 hoy Transporte tren a Cartagena
Gasto registrado: [1] 28/12/2026 | 12,50 € | Transporte | tren a Cartagena
> modificar 1 13,75 hoy Transporte
Gasto modificado: [1] 28/12/2026 | 13,75 € | Transporte | tren a Cartagena
> borrar 1
Gasto 1 borrado.
```

También se puede ejecutar un solo comando:

```
mvnw.cmd -q compile exec:java "-Dexec.args=registrar 12,50 hoy Transporte tren"
```

Si la ventana está abierta, los cambios hechos aquí se ven al cambiar de pestaña.
