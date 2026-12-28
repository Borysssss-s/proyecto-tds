# Gestión de Gastos — Proyecto TDS 2026/27

Aplicación de escritorio para registrar y controlar gastos personales: categorías, filtros, gráficas,
alertas de gasto, cuentas compartidas e importación de gastos desde ficheros externos.
Interfaz gráfica en JavaFX y persistencia con JDBC (SQLite).

## Integrantes

| Nombre | Correo | Subgrupo |
|---|---|---|
| Boryslav Tkachuk | boryslav.t@um.es | 2.3 |
| Diego Sergio Ballesta González | dsergio.ballesta@um.es | 3.4 |

## Cómo ejecutar

Solo hace falta un JDK 21 o superior. No hace falta instalar Maven: el proyecto incluye el Maven Wrapper.
Los comandos son para Windows; en Linux y macOS se escribe `./mvnw` en lugar de `mvnw.cmd`.

| Qué | Comando |
|---|---|
| Abrir la aplicación | `mvnw.cmd javafx:run` |
| Abrir la línea de comandos | `mvnw.cmd -q compile exec:java` |
| Pasar las pruebas | `mvnw.cmd test` |

La ventana y la línea de comandos usan los mismos datos. Se guardan en `.gestion-gastos/gastos.db`, dentro de la
carpeta del usuario.

## Documentación

- [Historias de usuario](docs/historias-usuario.md)
- [Modelo del dominio](docs/modelo-dominio.md): diagrama de clases y decisiones sobre el modelo
- [Diagrama de interacción](docs/diagrama-interaccion.md) de la HU-16, recibir una notificación
- [Arquitectura y decisiones de diseño](docs/arquitectura.md)
- [Patrones de diseño](docs/patrones.md)
- [Manual de usuario](docs/manual-usuario.md)
