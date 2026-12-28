# Patrones de diseño

## Estrategia: periodo de las alertas

**Problema.** Una alerta puede ser semanal o mensual, y se podrían añadir otros periodos.

**Solución.** `Alerta` no sabe calcular periodos: se lo pide a su `PeriodoAlerta`. `PeriodoSemanal` devuelve de lunes a
domingo y `PeriodoMensual`, del día 1 al último del mes. Un periodo anual sería una clase nueva, y `Alerta` no
cambiaría.

```mermaid
classDiagram
    direction LR
    class Alerta
    class PeriodoAlerta {
        <<interface>>
        +inicio(LocalDate) LocalDate
        +fin(LocalDate) LocalDate
    }
    Alerta --> PeriodoAlerta : periodo
    PeriodoAlerta <|.. PeriodoSemanal
    PeriodoAlerta <|.. PeriodoMensual
```

## Estrategia: reparto de las cuentas compartidas

**Problema.** Los gastos de una cuenta se reparten a partes iguales o por porcentajes.

**Solución.** `CuentaCompartida` le pregunta a su `PoliticaReparto` qué parte le toca a cada persona. Con
`RepartoEquitativo` y `RepartoPorPorcentajes` no hacen falta dos clases de cuenta ni un `if` en el cálculo del saldo.

## Adaptador: importación de ficheros

**Problema.** Cada banco exporta los gastos con sus propias columnas y su formato de fecha.

**Solución.** La aplicación solo conoce la interfaz `Importador`, que devuelve objetos `GastoImportado`.
`ImportadorCSVBanco` es el adaptador del fichero de ejemplo: lee sus columnas, convierte las fechas y los importes, y
traduce cada línea a ese formato común.

| Papel en el patrón | Clase |
|---|---|
| Objetivo, lo que espera la aplicación | `Importador` |
| Adaptador | `ImportadorCSVBanco` |
| Adaptado, lo que tiene otra forma | El fichero CSV del banco, separado en campos con `LectorCSV` |
| Cliente | `ControladorImportacion` |

## Método factoría: elección del importador

**Problema.** Al importar no se sabe de antemano qué adaptador hace falta.

**Solución.** `FactoriaImportadores.getImportador(fichero)` lee la primera línea y devuelve el importador que la
reconoce. Quien lo llama recibe un `Importador` y no sabe de qué clase es.

```mermaid
classDiagram
    direction LR
    class Importador {
        <<interface>>
        +reconoce(primeraLinea) boolean
        +importar(Path) List~GastoImportado~
    }
    class FactoriaImportadores {
        +getImportador(Path) Importador$
    }
    ControladorImportacion ..> FactoriaImportadores
    ControladorImportacion ..> Importador
    FactoriaImportadores ..> ImportadorCSVBanco : crea
    Importador <|.. ImportadorCSVBanco
```

Para añadir un formato hay que escribir su adaptador y añadir una línea a la lista `FORMATOS` de la factoría. El
controlador y la ventana no cambian.

## Singleton: configuración

`Configuracion` tiene una única instancia, accesible con `Configuracion.getInstancia()`. Hace falta porque JavaFX crea
los controladores de vista por su cuenta y no se les puede pasar nada por el constructor: desde ahí piden los
controladores de negocio. La instancia la elige el programa principal al arrancar. El negocio no usa el singleton,
porque recibe lo que necesita por el constructor.

## Repositorio: persistencia

Los controladores trabajan con interfaces como `GastoRepository` o `CuentaRepository`, que se usan como si fueran
colecciones. Las versiones `SQLiteImpl` contienen el SQL y las `MemoryImpl` guardan los datos en memoria para las
pruebas.

## Observador: comprobación de las alertas

**Problema.** Al registrar o modificar un gasto hay que comprobar las alertas, pero la gestión de gastos no debería
depender de ellas.

**Solución.** `ControladorGastos` avisa a sus `GastoListener`, sin saber quiénes son. `ControladorAlertas` es uno de
ellos. Quien los conecta es `Configuracion`.
