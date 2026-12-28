# Arquitectura y decisiones de diseño

## Capas

La aplicación separa la interfaz, el negocio y el almacenamiento, como en los ejemplos de prácticas.

```mermaid
flowchart TD
    subgraph Interfaz
        V["vista<br/>(ventanas JavaFX)"]
        C["consola<br/>(línea de comandos)"]
    end
    subgraph Negocio
        N["negocio.controladores"]
        M["negocio.modelo"]
    end
    subgraph Adaptadores
        R["adapters.repository<br/>(interfaces)"]
        I["adapters.repository.impl<br/>(SQLite y memoria)"]
        F["adapters.importacion"]
    end
    BD[("gastos.db")]
    V --> N
    C --> N
    N --> M
    N --> R
    N --> F
    I -. implementa .-> R
    I --> BD
```

| Paquete | Qué contiene |
|---|---|
| `tds.gastos` | Los dos programas principales (`App` y `AppConsola`) y la configuración |
| `tds.gastos.vista` | Un controlador de vista por cada FXML, `SceneManager` y los diálogos |
| `tds.gastos.consola` | La línea de comandos |
| `tds.gastos.negocio.controladores` | Las operaciones de la aplicación, una por historia de usuario |
| `tds.gastos.negocio.modelo` | Las clases del dominio y sus reglas |
| `tds.gastos.adapters.repository` | Qué se puede guardar y leer, sin decir cómo |
| `tds.gastos.adapters.repository.impl` | Cómo se guarda: con JDBC en SQLite, o en memoria para las pruebas |
| `tds.gastos.adapters.importacion` | Lectura de ficheros externos |

La interfaz no contiene reglas de negocio ni SQL. Por eso la ventana y la línea de comandos comparten todo lo demás.

## Controladores

Hay un controlador por cada tema, para que cada uno tenga una responsabilidad clara (alta cohesión).

```mermaid
classDiagram
    direction LR
    class ControladorGastos {
        +registrarGasto(...)
        +modificarGasto(...)
        +borrarGasto(id)
        +crearCategoria(nombre)
        +getGastos(filtro)
        +getTotalPorCategoria(filtro)
        +getGastosPorDia(filtro, mes)
    }
    class ControladorAlertas {
        +crearAlerta(...)
        +borrarAlerta(alerta)
        +getNotificaciones()
        +marcarLeida(notificacion)
    }
    class ControladorCuentas {
        +crearCuenta(...)
        +registrarGasto(...)
        +modificarGasto(...)
        +borrarGasto(id)
    }
    class ControladorImportacion {
        +importar(fichero)
    }
    class GastoListener {
        <<interface>>
        +gastoRegistrado(gasto)
        +gastoModificado(antes, despues)
    }
    class Transaccion {
        <<interface>>
        +ejecutarTodoONada(operaciones)
    }
    ControladorGastos --> "*" GastoListener : avisa
    ControladorAlertas ..|> GastoListener
    ControladorImportacion --> ControladorGastos
    ControladorImportacion --> ControladorCuentas
    ControladorImportacion --> Transaccion
    ControladorGastos --> GastoRepository
    ControladorGastos --> CategoriaRepository
    ControladorAlertas --> AlertaRepository
    ControladorAlertas --> NotificacionRepository
    ControladorCuentas --> CuentaRepository
```

`Configuracion` los crea y los conecta. Cada controlador recibe por el constructor las interfaces que necesita.

## Decisiones de diseño

1. **Los controladores dependen de interfaces.** `ConfiguracionSQLiteImpl` les pasa los repositorios de SQLite y
   `ConfiguracionMemoriaImpl`, los de memoria. Cambiar el almacenamiento no toca el negocio.
2. **Dos tipos de error.** Un dato mal puesto por el usuario lanza `DatoInvalidoException`, que lleva el nombre del
   campo para que la ventana lo marque en rojo. Un error de programación lanza las excepciones habituales de Java
   (`IllegalArgumentException`, `NullPointerException`), con las comprobaciones de Guava.
3. **Diseño por contrato.** Las precondiciones se comprueban en los constructores y al principio de los métodos, y
   están escritas en los comentarios. Un objeto del dominio no puede existir con datos incorrectos.
4. **La importación es todo o nada.** `BaseDatosSQLite` implementa `Transaccion`: las operaciones de los repositorios
   que se hacen dentro usan la misma conexión JDBC. Si algo falla, *rollback*. El controlador solo conoce la
   interfaz, así que no sabe que hay una base de datos.
5. **El importador no repite reglas.** `ControladorImportacion` guarda los gastos con los otros controladores. Un
   gasto importado pasa las mismas comprobaciones que uno escrito a mano, y también puede hacer saltar una alerta.
6. **Los importes se guardan como texto.** SQLite no tiene un tipo decimal exacto y con `REAL` habría errores de
   redondeo. Al leerlos se convierten otra vez en `BigDecimal`.
7. **La base de datos también protege los datos.** Las claves foráneas impiden guardar un gasto de una categoría que
   no existe, o pagado por alguien que no es de la cuenta.
8. **Un solo formulario de gasto.** La pestaña de gastos y la de cuentas compartidas usan el mismo FXML. No sabe qué
   se hace con los datos: se los pasa a la pestaña que lo contiene.
9. **Un solo sitio para los formatos.** `Formato` lee y escribe los importes y las fechas. Así la ventana y la línea
   de comandos aceptan lo mismo: `12,50` y `12.50`, y las fechas como día/mes/año.
10. **El calendario está hecho a mano.** El enunciado propone CalendarFX, pero para ver los gastos de un mes basta con
    una cuadrícula y se evita una dependencia grande.

## Pruebas

Las pruebas usan JUnit 5 y se ejecutan con `mvnw.cmd test`.

- El dominio se prueba solo, con los ejemplos del enunciado y de las historias de usuario.
- Los repositorios de gastos, categorías y cuentas tienen una misma batería de pruebas, que se pasa a la versión de
  memoria y a la de SQLite.
- La importación se prueba con el fichero de ejemplo del Aula Virtual.
- Las ventanas se cargan con datos de prueba, se rellenan los formularios y se comprueba lo que muestran.
