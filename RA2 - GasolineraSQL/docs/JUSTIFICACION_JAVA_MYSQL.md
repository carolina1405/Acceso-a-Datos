# Justificación del modelo Java y su correspondencia con MySQL

Este documento explica las decisiones de diseño del modelo Java de la Fase 1 y cómo se representan en la base de datos `gasolinera`. No se incluye diagrama entidad-relación.

## Separación de responsabilidades

El proyecto mantiene tres capas diferenciadas:

- **Modelo de dominio** (`Gasolinera`, `Empleado`, `Producto`, `VentaTienda`, etc.): contiene atributos, validaciones y comportamiento. No abre conexiones ni ejecuta SQL.
- **Lógica de aplicación** (`Menu`, `OperacionesMenu`, `MigraCSVToJson`, `DemoProductos`): coordina las operaciones y la interacción con el usuario.
- **Almacenamiento** (`Almacenamiento`, `AlmacenamientoCSV`, `AlmacenamientoJSON`, `AlmacenamientoSQL`): implementa la persistencia. En la Fase 1, `AlmacenamientoSQL` solo valida la configuración y comprueba la conexión JDBC; el CRUD se implementa en la fase siguiente.

Esta separación permite conservar CSV y JSON y añadir MySQL sin cambiar las clases del dominio.

## Identidad técnica frente a referencias de negocio

El enunciado exige una clave primaria técnica y única por tabla, formada por un entero autoincremental. Por eso todas las tablas usan `id BIGINT UNSIGNED AUTO_INCREMENT` y las referencias de negocio se guardan en columnas independientes con `UNIQUE`:

| Concepto Java | Referencia de negocio | Columna SQL |
|---|---|---|
| `Cliente.codigoCliente` (`int`) | Código único de cliente | `clientes.codigo_cliente INT UNSIGNED UNIQUE` |
| `TarjetaFidelizacion.numero` (`String`) | Número único de tarjeta | `tarjetas_fidelizacion.numero_tarjeta VARCHAR(50) UNIQUE` |
| `Gasolinera.codigoEstacion` (`String`) | Código único de estación | `estaciones.codigo_estacion VARCHAR(30) UNIQUE` |
| `Surtidor.codigoEquipo` (`String`) | Código único de equipo | `surtidores.codigo_equipo VARCHAR(30) UNIQUE` |
| `Empleado.numeroInterno` (`int`) | Número interno único | `empleados.numero_interno VARCHAR(30) UNIQUE` |
| `Producto.referencia` (`String`) | Referencia comercial única | `productos.referencia_comercial VARCHAR(50) UNIQUE` |
| `Proveedor.codigoProveedor` (`String`) | Código único de proveedor | `proveedores.codigo_proveedor VARCHAR(30) UNIQUE` |
| `CampaniaPromocional.codigo` (`String`) | Código único de campaña | `campanias_promocionales.codigo_campania VARCHAR(30) UNIQUE` |
| `VentaTienda.referenciaTicket` (`String`) | Ticket único en la empresa | `ventas_tienda.referencia_ticket VARCHAR(50) UNIQUE` |
| `Incidencia.referencia` (`String`) | Referencia única de incidencia | `incidencias.referencia VARCHAR(50) UNIQUE` |

Al construir objetos desde la base de datos, el `id` técnico se conserva en la capa de persistencia y las referencias de negocio siguen siendo las que usa el dominio. Los objetos nuevos pueden crearse sin `id` y recibirlo después del `INSERT`.

### Desajuste documentado: `Empleado.numeroInterno`

En Java el número interno es `int`, mientras que en SQL es `VARCHAR(30)` para admitir códigos como `EMP-001`. No se ha cambiado el modelo Java en esta fase porque afecta a constructores, comparaciones y a la lectura de CSV/JSON ya existentes. La conversión se resolverá en la capa JDBC de la fase siguiente: al leer se extraerá la parte numérica o se mantendrá el código completo en una propiedad auxiliar; al escribir se formateará con el prefijo acordado. Queda registrado como punto pendiente en `REGLAS_NEGOCIO.md`.

## Tipos Java y tipos SQL

| Dato Java | Tipo SQL | Motivo |
|---|---|---|
| `BigDecimal` para precios e importes | `DECIMAL(12,2) UNSIGNED` | Evita errores de coma flotante y fija dos decimales. |
| `BigDecimal` para cantidades de líneas y devoluciones | `DECIMAL(15,6) UNSIGNED` | Admite la precisión máxima de pesada de seis decimales sin reducir los dígitos enteros disponibles; los litros de repostaje permanecen en `DECIMAL(12,3)`. |
| `LocalDate` | `DATE` | Fechas sin hora. |
| `LocalDateTime` | `DATETIME` | Fechas con hora. |
| Enumeraciones (`ModalidadProducto`, `EstadoCobroVenta`, `MedioPago`, etc.) | `ENUM` | Limita los valores válidos y coincide con las constantes Java. |
| `boolean` | `BOOLEAN` | `devoluciones.apta_para_reventa`. |

Java normaliza los importes con `Producto.ESCALA_MONETARIA` (2 decimales) y `Producto.REDONDEO_MONETARIO` (`HALF_UP`). En SQL, las columnas `DECIMAL` y los triggers usan el mismo criterio de redondeo para el importe de las líneas.

## Herencia y jerarquías

### Pagos

`Pago` es la clase base común de `PagoRepostaje` y `CobroTienda`. En MySQL se han elegido dos tablas independientes:

- `pagos_repostaje`: conserva el formato histórico (fecha, importe, litros y combustible) sin reinterpretar los registros antiguos.
- `cobros_tienda`: añade venta, fecha y hora y medio de pago.

No se usa una única tabla con columnas opcionales porque los dos tipos tienen datos y reglas diferentes. Los campos comunes (`importe`) se repiten con el mismo tipo, lo que permite integrarlos en la capa de aplicación sin mezclar sus significados.

### Funciones del personal

`AsignacionFuncion` es abstracta y tiene cuatro subclases: `AsignacionCajero`, `AsignacionExpendedor`, `AsignacionResponsableTienda` y `AsignacionJefeEstacion`. Se representa con una tabla común y cuatro tablas de condiciones específicas:

- `asignaciones_funciones`: empleado, tipo, fecha de inicio y fecha de fin.
- `asignaciones_cajero`: límite de devoluciones.
- `asignaciones_expendedor`: número de acreditación y caducidad.
- `asignaciones_responsable_tienda`: presupuesto de compras.
- `asignaciones_jefe_estacion`: nivel de autorización.

Cada tabla específica tiene `asignacion_id UNIQUE` y `ON DELETE CASCADE`. Así se conserva el historial de periodos, se permiten funciones distintas simultáneas y se impide el solape de la misma función mediante triggers. La coherencia entre `tipo` y la tabla específica no puede imponerse solo con claves foráneas; se controlará en la aplicación o con un trigger adicional en la fase siguiente.

### Modalidades de producto

`Producto` es abstracta y se especializa en `ProductoEnvasado` y `ProductoGranel`. Se representa con:

- `productos`: referencia, descripción, precio vigente, modalidad y estado.
- `productos_envasados`: formato del envase.
- `productos_granel`: precisión de pesada.

La modalidad se guarda como `ENUM` y un trigger impide cambiarla. La obligación de que exista exactamente la fila específica correspondiente a la modalidad queda pendiente de un control de conjunto. El cálculo del importe se hace en Java según la subclase; la base de datos comprueba que el importe guardado coincida con `ROUND(cantidad * precio_unitario, 2)`.

## Asociaciones y relaciones

| Relación Java | Representación SQL |
|---|---|
| `Gasolinera` ↔ `Ficha` (1:1 fuerte) | `fichas.estacion_id UNIQUE` con FK a `estaciones`; el alta conjunta se hace en una transacción. |
| `Gasolinera` → `Surtidor` (1:N) | `surtidores.estacion_id`. |
| `Cliente` ↔ `TarjetaFidelizacion` (1:1 opcional) | `tarjetas_fidelizacion.cliente_id UNIQUE` y nulable. |
| `Empleado` → `Empleado` (supervisor) | `empleados.supervisor_id` autorreferente y nulable. |
| `Empleado` → `AsignacionFuncion` (1:N) | `asignaciones_funciones.empleado_id`. |
| `Proveedor` ↔ `Producto` (N:M con datos) | `acuerdos_suministro` con (`proveedor_id`, `producto_id`) único. |
| `CampaniaPromocional` ↔ `Cliente` (N:M con fecha) | `inscripciones_campania` con (`campania_id`, `cliente_id`) único. |
| `VentaTienda` → `LineaVentaTienda` (1:N) | `lineas_venta_tienda.venta_id` y (`venta_id`, `numero_orden`) único. |
| `VentaTienda` → `CobroTienda` (1:N) | `cobros_tienda.venta_id`. |
| `LineaVentaTienda` → `Devolucion` (1:N) | `devoluciones.linea_venta_id`. |
| `Incidencia` → `Empleado` (responsable opcional) | `incidencias.responsable_id` nulable. |

Las relaciones 1:1 se refuerzan con `UNIQUE` en la clave foránea. Las N:M con datos propios usan una tabla intermedia con clave primaria técnica y una clave única compuesta por la pareja de referencias.

## Datos históricos

- **Precio aplicado en una línea**: `lineas_venta_tienda.precio_unitario` e `importe` se guardan en la propia línea. Un cambio posterior en `productos.precio_venta_vigente` no los recalcula.
- **Estación de una venta anterior**: `ventas_tienda.estacion_id` conserva la estación del momento, aunque el empleado cambie después de adscripción.
- **Funciones del personal**: cada periodo es una fila con sus condiciones; finalizar una función no borra el historial.
- **Responsable de una incidencia**: solo se conserva el actual, tal como pide la Fase 1.
- **Historial de precios**: lo genera un trigger de MySQL, no Java, y se revierte si la transacción se deshace.

## Consecuencias sobre CSV y JSON

Las clases nuevas no modifican el formato de los archivos CSV/JSON existentes. `Cliente` conserva el constructor antiguo y los conversores siguen funcionando. `PagoRepostaje` mantiene sus campos y su lectura. La ampliación del dominio convive con las alternativas anteriores; el menú sigue usando `AlmacenamientoJSON`.
