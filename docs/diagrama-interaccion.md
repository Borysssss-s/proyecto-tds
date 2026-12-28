# Diagrama de interacción

Historia elegida: **HU-16, recibir una notificación al superar un límite**.

El usuario tiene una alerta mensual de 100 € y ha gastado 90 € este mes. Registra un gasto de 20 €.

```mermaid
sequenceDiagram
    actor Usuario
    participant V as GastosController
    participant CG as ControladorGastos
    participant RG as GastoRepository
    participant CA as ControladorAlertas
    participant A as Alerta
    participant P as PeriodoMensual
    participant RN as NotificacionRepository

    Usuario->>V: guardar(20 €, fecha, categoría)
    V->>CG: registrarGasto(importe, fecha, categoria, descripcion)
    create participant G as nuevo: Gasto
    CG->>G: new Gasto(importe, fecha, categoria, descripcion)
    CG->>RG: addGasto(nuevo)
    RG-->>CG: guardado, con su id
    CG->>CA: gastoRegistrado(guardado)
    CA->>RG: getGastos()
    RG-->>CA: gastos
    loop por cada alerta
        CA->>A: comprobar(gastos, guardado)
        A->>P: inicio(fecha)
        P-->>A: día 1 del mes
        A->>P: fin(fecha)
        P-->>A: último día del mes
        Note over A: antes 90 €, ahora 110 €:<br/>se acaba de superar
        create participant N as aviso: Notificacion
        A->>N: new Notificacion(ahora, mensaje)
        A-->>CA: Optional con el aviso
        CA->>RN: addNotificacion(aviso)
    end
    CG-->>V: guardado
    V->>CA: getNotificacionesPosteriores(ultimoAviso)
    CA-->>V: aviso
    V-->>Usuario: "Has superado un límite"
```

## Responsabilidades (GRASP)

- **Controlador.** La vista no hace nada por su cuenta: delega en `ControladorGastos`.
- **Creador.** `Alerta` crea la `Notificacion`, porque tiene los datos del mensaje: el límite, el periodo y el total.
- **Experto en información.** `Alerta` decide si se ha superado el límite, porque es quien lo conoce.
- **Polimorfismo.** `Alerta` le pide las fechas a su `PeriodoAlerta` sin preguntar de qué tipo es.
- **Bajo acoplamiento.** `ControladorGastos` no conoce las alertas: solo avisa a sus `GastoListener`.
