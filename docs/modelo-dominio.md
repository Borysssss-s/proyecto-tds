# Modelo del dominio

GitHub muestra el diagrama directamente (formato Mermaid). Como en el taller de modelado, solo aparecen los
atributos y métodos más importantes.

## Diagrama de clases

```mermaid
classDiagram
    direction LR

    class Categoria {
        -String nombre
        -boolean predefinida
    }

    class Gasto {
        -long id
        -String descripcion
        -BigDecimal importe
        -LocalDate fecha
    }

    class GastoCompartido {
        +pagadoPor(Persona) boolean
    }

    class Persona {
        -String nombre
    }

    class CuentaCompartida {
        -long id
        -String nombre
        +registrarGasto(GastoCompartido)
        +getSaldo(Persona) BigDecimal
        +getSaldos() Map~Persona, BigDecimal~
        +getTotal() BigDecimal
    }

    class PoliticaReparto {
        <<interface>>
        +getParte(Persona, BigDecimal, List~Persona~) BigDecimal
        +comprobar(List~Persona~)
    }
    class RepartoEquitativo
    class RepartoPorPorcentajes {
        -Map~Persona, BigDecimal~ porcentajes
    }

    class Alerta {
        -long id
        -BigDecimal limite
        +comprobar(gastos, Gasto nuevo) Optional~Notificacion~
        +comprobarModificacion(gastos, Gasto antes, Gasto despues) Optional~Notificacion~
    }

    class PeriodoAlerta {
        <<interface>>
        +inicio(LocalDate) LocalDate
        +fin(LocalDate) LocalDate
    }
    class PeriodoSemanal
    class PeriodoMensual

    class Notificacion {
        -long id
        -LocalDateTime fecha
        -String mensaje
        -boolean leida
        +marcarLeida()
    }

    Gasto --> "1" Categoria : categoria
    GastoCompartido *-- "1" Gasto : datos
    GastoCompartido --> "1" Persona : pagador
    CuentaCompartida --> "2..*" Persona : participantes
    CuentaCompartida *-- "*" GastoCompartido : gastos
    CuentaCompartida --> "1" PoliticaReparto : reparto
    PoliticaReparto <|.. RepartoEquitativo
    PoliticaReparto <|.. RepartoPorPorcentajes
    Alerta --> "1" PeriodoAlerta : periodo
    Alerta --> "0..1" Categoria : categoria
    PeriodoAlerta <|.. PeriodoSemanal
    PeriodoAlerta <|.. PeriodoMensual
    Alerta ..> Notificacion : crea
```

Los controladores, los repositorios y el importador no son clases del dominio. Están explicados en
[Arquitectura y decisiones de diseño](arquitectura.md).

## Decisiones sobre el modelo

1. **`Categoria` es una clase y no un `enum`.** El usuario puede crear categorías nuevas. Las que vienen con la
   aplicación se marcan como `predefinida`. Dos categorías son iguales si tienen el mismo nombre, sin distinguir
   mayúsculas.
2. **Los importes son `BigDecimal`.** Con `double` aparecen errores de redondeo con dinero
   (0,1 + 0,2 ≠ 0,3).
3. **El saldo de una cuenta compartida se calcula y no se guarda.** El saldo de una persona es lo que ha pagado
   menos su parte de todos los gastos de la cuenta. Así nunca se queda desincronizado y no hay que actualizarlo
   al modificar un gasto. La suma de los saldos es siempre 0, también cuando el reparto no es exacto: en un gasto de
   10 € entre tres, las partes son 3,34, 3,33 y 3,33.
4. **Reparto con patrón Estrategia (`PoliticaReparto`).** La cuenta no sabe cómo se reparte. Le pregunta su parte
   a la política: `RepartoEquitativo` divide entre el número de personas y `RepartoPorPorcentajes` aplica el
   porcentaje de cada una (y comprueba al crearse que suman 100). Así no hacen falta dos clases de cuenta.
5. **La lista de personas de una cuenta no se puede modificar.** Se recibe en el constructor, se guarda como
   `List.copyOf(...)` y no hay métodos para añadir ni quitar personas.
6. **Alertas con patrón Estrategia (`PeriodoAlerta`).** Lo obligatorio del enunciado. La alerta le pide al periodo
   el inicio y el fin del periodo de la fecha del gasto (lunes a domingo, o día 1 a fin de mes). Después suma con
   un *stream* los gastos de ese periodo y de su categoría, si la tiene. Para añadir, por ejemplo, un periodo
   anual basta con una clase nueva.
7. **Solo se avisa al cruzar el límite.** La alerta notifica cuando el total del periodo era menor o igual que el
   límite y con el gasto nuevo, o con el cambio en uno ya registrado, lo supera. Así no se repite el aviso con cada
   gasto del mismo periodo (HU-16).
8. **Las notificaciones se guardan aparte de las alertas.** El historial no se pierde si se borra la alerta
   (HU-18). Para eso la notificación guarda su propio mensaje de texto.
9. **Filtros como `Predicate<Gasto>`.** Cada filtro devuelve un predicado y se combinan con `and(...)`.
   Si no hay filtros se usa `g -> true`. Encaja con el uso de lambdas y *streams* que se evalúa.
10. **`GastoCompartido` tiene un `Gasto`, no hereda de él.** Si heredara, a las gráficas, los filtros y las alertas les
    podrían llegar gastos compartidos y habría que descartarlos con `instanceof`. Con la composición se aprovechan
    las comprobaciones de `Gasto` y cada parte trabaja con su clase.
11. **`Gasto` y `GastoCompartido` son inmutables.** Modificar un gasto es crear otro con el mismo id y sustituirlo en
    el repositorio. Dos gastos guardados son iguales si tienen el mismo id.
12. **La notificación no apunta a su alerta.** La alerta la crea (`comprobar` devuelve un `Optional<Notificacion>`),
    pero la notificación solo guarda fecha, mensaje y si está leída. Por eso en el diagrama hay una dependencia y no
    una asociación: si se borra la alerta, el historial sigue igual (decisión 8).
13. **Los gastos de las cuentas compartidas no cuentan en la consulta ni en las alertas.** Esas partes usan solo los
    gastos personales. Cada cuenta compartida tiene su propia vista de gastos y saldos.

## Una errata en el ejemplo del enunciado

El enunciado dice que, después de los 30 € de Raquel y los 9 € de Luis, el saldo de Luis es −7 €. Con sus propias
reglas sale **−4 €**: Luis debía 10, ha pagado 9 y su parte de esos 9 es 3, así que −10 + 9 − 3 = −4. Además, con −4
los saldos suman 0 (17 − 4 − 13), y con −7 sumarían −3. La aplicación calcula −4.
