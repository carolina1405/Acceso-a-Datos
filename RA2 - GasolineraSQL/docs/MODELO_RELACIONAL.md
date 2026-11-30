# Modelo relacional y diccionario de datos

Este documento describe el modelo relacional de la base de datos `gasolinera`. No incluye diagrama entidad-relación, tal como exige el enunciado. El DDL ejecutable está en `sql/01_esquema.sql`, los triggers en `sql/01_esquema.sql` y `sql/02_triggers.sql`, y los datos de ejemplo en `sql/03_datos.sql`.

## Convenciones generales

- Todas las tablas usan `ENGINE=InnoDB`, `utf8mb4` y `utf8mb4_unicode_ci`.
- Todas las tablas tienen una clave primaria técnica formada por un único `BIGINT UNSIGNED NOT NULL AUTO_INCREMENT` llamado `id`.
- Las referencias de negocio (códigos, números, referencias comerciales) son columnas independientes con `UNIQUE` cuando el caso exige que no se repitan.
- Las relaciones entre tablas se representan con claves foráneas. Las acciones `ON UPDATE` y `ON DELETE` se indican en cada tabla.
- Los importes y precios usan `DECIMAL(12,2)`; las cantidades de líneas y devoluciones usan `DECIMAL(15,6)`, para admitir la precisión de pesada máxima de seis decimales sin reducir los dígitos enteros disponibles; los litros de repostaje usan `DECIMAL(12,3)`. Las fechas usan `DATE` y las fechas con hora usan `DATETIME`.
- Las columnas `NULL` representan información opcional. Las columnas `NOT NULL` son obligatorias.
- Los `CHECK` se usan para reglas de una sola fila. Las reglas que afectan a varias filas se resuelven con triggers o quedan identificadas como pendientes en `REGLAS_NEGOCIO.md`.

## Resumen de tablas

| Tabla | Finalidad | Clave de negocio única |
|---|---|---|
| `estaciones` | Estaciones de servicio de la empresa. | `codigo_estacion` |
| `fichas` | Configuración de facturación de cada estación. | `codigo_configuracion`, `estacion_id` |
| `surtidores` | Equipos de dispensación de cada estación. | `codigo_equipo`, (`estacion_id`, `numero_visible`) |
| `clientes` | Clientes registrados. | `codigo_cliente` |
| `tarjetas_fidelizacion` | Tarjetas emitidas, con o sin titular. | `numero_tarjeta`, `cliente_id` |
| `empleados` | Personal de la empresa y su adscripción actual. | `numero_interno`, `documento_identidad` |
| `asignaciones_funciones` | Periodos de funciones del personal. | — (se controla el solape por trigger) |
| `asignaciones_cajero` | Condición específica de cajero. | `asignacion_id` |
| `asignaciones_expendedor` | Condición específica de expendedor. | `asignacion_id` |
| `asignaciones_responsable_tienda` | Condición específica de responsable de tienda. | `asignacion_id` |
| `asignaciones_jefe_estacion` | Condición específica de jefe de estación. | `asignacion_id` |
| `proveedores` | Proveedores con al menos un acuerdo. | `codigo_proveedor`, `identificacion_fiscal` |
| `productos` | Catálogo de productos de tienda. | `referencia_comercial` |
| `productos_envasados` | Datos específicos de productos envasados. | `producto_id` |
| `productos_granel` | Datos específicos de productos a granel. | `producto_id` |
| `acuerdos_suministro` | Acuerdos vigentes proveedor-producto. | (`proveedor_id`, `producto_id`) |
| `pagos_repostaje` | Pagos históricos de repostaje. | `codigo_pago` |
| `campanias_promocionales` | Campañas promocionales. | `codigo_campania` |
| `inscripciones_campania` | Inscripciones de clientes en campañas. | (`campania_id`, `cliente_id`) |
| `ventas_tienda` | Tickets de venta de tienda. | `referencia_ticket` |
| `lineas_venta_tienda` | Líneas de cada ticket. | (`venta_id`, `numero_orden`) |
| `cobros_tienda` | Cobros parciales o totales de una venta. | — |
| `devoluciones` | Devoluciones de líneas de venta. | — |
| `incidencias` | Incidencias de cada estación. | `referencia` |
| `historial_precios` | Cambios reales de precio de productos. | — |

## Diccionario de datos

### `estaciones`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `codigo_estacion` | `VARCHAR(30)` | No | — | `UNIQUE` | Código interno único en la empresa. |
| `nombre_comercial` | `VARCHAR(100)` | No | — | — | Nombre comercial. |
| `direccion` | `VARCHAR(255)` | No | — | — | Dirección. |
| `telefono` | `VARCHAR(30)` | Sí | `NULL` | — | Teléfono de contacto. |
| `fecha_apertura` | `DATE` | No | — | — | Fecha de apertura. |

### `fichas`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `estacion_id` | `BIGINT UNSIGNED` | No | — | `UNIQUE`, FK → `estaciones.id` | Estación propietaria. |
| `codigo_configuracion` | `VARCHAR(30)` | No | — | `UNIQUE` | Código usado por soporte. |
| `serie_tickets` | `VARCHAR(20)` | No | — | — | Serie de los tickets. |
| `siguiente_numero` | `INT UNSIGNED` | No | — | — | Siguiente número a utilizar. |
| `texto_pie` | `VARCHAR(255)` | No | — | — | Texto del pie de los justificantes. |

Relación: `fichas.estacion_id` → `estaciones.id`, `ON UPDATE RESTRICT`, `ON DELETE RESTRICT`. La unicidad de `estacion_id` garantiza como máximo una ficha por estación. El trigger `trg_fichas_estacion_estable` impide trasladar una ficha a otra estación. La obligación de que toda estación tenga ficha se consigue con el alta conjunta en la aplicación, dentro de una transacción; queda documentada como regla pendiente de un control de conjunto.

### `surtidores`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `estacion_id` | `BIGINT UNSIGNED` | No | — | FK → `estaciones.id` | Estación a la que pertenece. |
| `codigo_equipo` | `VARCHAR(30)` | No | — | `UNIQUE` | Código único en toda la empresa. |
| `numero_visible` | `VARCHAR(20)` | No | — | `UNIQUE` con `estacion_id` | Número visible dentro de la estación. |
| `combustible` | `ENUM` | No | — | Valores `GASOLINA`, `DIÉSEL`, `GASES_Y_ALTERNATIVOS` | Combustible dispensado. |
| `estado` | `ENUM` | No | `OPERATIVO` | Valores `OPERATIVO`, `AVERIADO`, `EN_MANTENIMIENTO` | Estado de servicio. |

Relación: `surtidores.estacion_id` → `estaciones.id`, `ON UPDATE RESTRICT`, `ON DELETE RESTRICT`. La combinación (`estacion_id`, `numero_visible`) es única; el mismo número puede repetirse en estaciones distintas. Los triggers `trg_surtidores_no_ultimo_delete` y `trg_surtidores_no_ultimo_update` impiden borrar o trasladar el último surtidor de una estación.

### `clientes`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `codigo_cliente` | `INT UNSIGNED` | No | — | `UNIQUE` | Código de negocio único. |
| `nombre` | `VARCHAR(100)` | No | — | — | Nombre. |
| `telefono` | `VARCHAR(30)` | Sí | `NULL` | — | Teléfono. |
| `email` | `VARCHAR(150)` | Sí | `NULL` | — | Correo electrónico. |
| `matricula` | `VARCHAR(20)` | Sí | `NULL` | — | Matrícula opcional. |

Restricción `chk_clientes_contacto`: debe existir teléfono o correo, con valor no vacío. La matrícula puede faltar.

### `tarjetas_fidelizacion`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `numero_tarjeta` | `VARCHAR(50)` | No | — | `UNIQUE` | Número único de tarjeta. |
| `fecha_emision` | `DATE` | No | — | — | Fecha de emisión. |
| `cliente_id` | `BIGINT UNSIGNED` | Sí | `NULL` | `UNIQUE`, FK → `clientes.id` | Titular, si ya se entregó. |
| `fecha_asignacion` | `DATE` | Sí | `NULL` | — | Fecha de asignación. |

Relación: `tarjetas_fidelizacion.cliente_id` → `clientes.id`, `ON UPDATE RESTRICT`, `ON DELETE RESTRICT`. No se puede borrar un cliente con una tarjeta asignada: así se conserva el historial y no se deja una fecha de asignación sin titular. La unicidad de `cliente_id` garantiza como máximo una tarjeta por cliente. `chk_tarjetas_asignacion` exige que titular y fecha de asignación estén ambos informados o ambos ausentes, y que la asignación no sea anterior a la emisión. El trigger `trg_tarjetas_no_reasignar` impide cambiar el titular o la fecha de una tarjeta ya asignada.

### `empleados`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `numero_interno` | `VARCHAR(30)` | No | — | `UNIQUE` | Número interno único. |
| `documento_identidad` | `VARCHAR(30)` | No | — | `UNIQUE` | Documento de identidad único. |
| `nombre` | `VARCHAR(100)` | No | — | — | Nombre. |
| `telefono` | `VARCHAR(30)` | Sí | `NULL` | — | Teléfono. |
| `email` | `VARCHAR(150)` | Sí | `NULL` | — | Correo electrónico. |
| `fecha_incorporacion` | `DATE` | No | — | — | Fecha de incorporación. |
| `estacion_id` | `BIGINT UNSIGNED` | No | — | FK → `estaciones.id` | Adscripción actual. |
| `supervisor_id` | `BIGINT UNSIGNED` | Sí | `NULL` | FK → `empleados.id` | Supervisor actual, si existe. |

Relaciones: `estacion_id` → `estaciones.id`, `ON UPDATE RESTRICT`, `ON DELETE RESTRICT`; `supervisor_id` → `empleados.id`, `ON UPDATE RESTRICT`, `ON DELETE SET NULL`. Los triggers `trg_empleados_supervisor_insert/update` impiden la autosupervisión. Los ciclos de supervisión quedan pendientes de control adicional.

### `asignaciones_funciones`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico del periodo. |
| `empleado_id` | `BIGINT UNSIGNED` | No | — | FK → `empleados.id` | Empleado que desempeña la función. |
| `tipo` | `ENUM` | No | — | `CAJERO`, `EXPENDEDOR`, `RESPONSABLE_TIENDA`, `JEFE_ESTACION` | Función desempeñada. |
| `fecha_inicio` | `DATE` | No | — | — | Inicio del periodo. |
| `fecha_fin` | `DATE` | Sí | `NULL` | — | Fin del periodo, si ya terminó. |

Relación: `empleado_id` → `empleados.id`, `ON UPDATE RESTRICT`, `ON DELETE RESTRICT`. `chk_asignaciones_fecha` exige que `fecha_fin` no sea anterior a `fecha_inicio`. Los triggers `trg_asignaciones_sin_solape_insert/update` impiden periodos solapados de la misma función para el mismo empleado. Las funciones distintas sí pueden solaparse. Un empleado puede no tener ninguna fila en esta tabla.

### `asignaciones_cajero`, `asignaciones_expendedor`, `asignaciones_responsable_tienda` y `asignaciones_jefe_estacion`

Cada tabla guarda las condiciones específicas de un periodo de la función correspondiente.

| Tabla | Columnas propias | Restricciones |
|---|---|---|
| `asignaciones_cajero` | `limite_devoluciones DECIMAL(12,2) UNSIGNED NOT NULL` | `asignacion_id` `UNIQUE`, FK → `asignaciones_funciones.id` con `ON DELETE CASCADE`. |
| `asignaciones_expendedor` | `numero_acreditacion VARCHAR(50) NOT NULL`, `fecha_caducidad DATE NOT NULL` | `asignacion_id` `UNIQUE`, FK con `ON DELETE CASCADE`. |
| `asignaciones_responsable_tienda` | `presupuesto_compras DECIMAL(12,2) UNSIGNED NOT NULL` | `asignacion_id` `UNIQUE`, FK con `ON DELETE CASCADE`. |
| `asignaciones_jefe_estacion` | `nivel_autorizacion TINYINT UNSIGNED NOT NULL` | `asignacion_id` `UNIQUE`, FK con `ON DELETE CASCADE`. |

Todas tienen `id BIGINT UNSIGNED AUTO_INCREMENT` como PK. La coherencia entre `tipo` y la tabla de subtipo no se puede garantizar solo con estas claves; queda pendiente un control adicional (ver `REGLAS_NEGOCIO.md`).

### `proveedores`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `codigo_proveedor` | `VARCHAR(30)` | No | — | `UNIQUE` | Código interno único. |
| `identificacion_fiscal` | `VARCHAR(30)` | No | — | `UNIQUE` | Identificación fiscal única. |
| `razon_social` | `VARCHAR(150)` | No | — | — | Razón social. |
| `telefono` | `VARCHAR(30)` | Sí | `NULL` | — | Teléfono. |
| `email` | `VARCHAR(150)` | Sí | `NULL` | — | Correo electrónico. |

Restricción `chk_proveedores_contacto`: debe existir teléfono o correo, con valor no vacío.

### `productos`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `referencia_comercial` | `VARCHAR(50)` | No | — | `UNIQUE` | Referencia comercial única. |
| `descripcion` | `VARCHAR(255)` | No | — | — | Descripción. |
| `precio_venta_vigente` | `DECIMAL(12,2) UNSIGNED` | No | — | `CHECK > 0` | Precio de venta actual. |
| `modalidad` | `ENUM` | No | — | `ENVASADO`, `GRANEL` | Modalidad de venta. |
| `estado` | `ENUM` | No | `ACTIVO` | `ACTIVO`, `RETIRADO` | Estado de comercialización. |

`chk_productos_precio` exige precio mayor que cero. La modalidad es obligatoria y el trigger `trg_productos_modalidad_estable` impide cambiarla. Los productos retirados permanecen en el catálogo.

### `productos_envasados` y `productos_granel`

| Tabla | Columnas propias | Restricciones |
|---|---|---|
| `productos_envasados` | `formato_envase VARCHAR(50) NOT NULL` | `producto_id` `UNIQUE`, FK → `productos.id` con `ON DELETE RESTRICT`. |
| `productos_granel` | `precision_pesada TINYINT UNSIGNED NOT NULL` | `producto_id` `UNIQUE`, FK con `ON DELETE RESTRICT`, `CHECK (precision_pesada BETWEEN 0 AND 6)`. Las cantidades de venta y devolución admiten hasta 6 decimales. |

Ambas tienen `id BIGINT UNSIGNED AUTO_INCREMENT` como PK. La correspondencia entre `productos.modalidad` y la tabla de subtipo queda pendiente de un control adicional.

### `acuerdos_suministro`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `proveedor_id` | `BIGINT UNSIGNED` | No | — | FK → `proveedores.id` | Proveedor del acuerdo. |
| `producto_id` | `BIGINT UNSIGNED` | No | — | FK → `productos.id` | Producto suministrado. |
| `referencia_proveedor` | `VARCHAR(50)` | No | — | — | Referencia usada por el proveedor. |
| `precio_compra` | `DECIMAL(12,2) UNSIGNED` | No | — | `CHECK > 0` | Precio de compra acordado. |
| `plazo_entrega_dias` | `TINYINT UNSIGNED` | No | — | `CHECK > 0` | Plazo habitual de entrega. |

Relaciones: `proveedor_id` → `proveedores.id` y `producto_id` → `productos.id`, ambas con `ON UPDATE RESTRICT` y `ON DELETE RESTRICT`. La combinación (`proveedor_id`, `producto_id`) es única. Los triggers `trg_acuerdos_no_ultimo_proveedor_delete`, `trg_acuerdos_no_ultimo_producto_delete` y `trg_acuerdos_no_ultimo_update` impiden eliminar o trasladar el último acuerdo y dejar aislado a un proveedor o a un producto.

### `pagos_repostaje`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `codigo_pago` | `INT UNSIGNED` | No | — | `UNIQUE` | Código de negocio del pago. |
| `cliente_id` | `BIGINT UNSIGNED` | No | — | FK → `clientes.id` | Cliente que realizó el repostaje. |
| `fecha` | `DATE` | No | — | — | Fecha del pago. |
| `importe` | `DECIMAL(12,2) UNSIGNED` | No | — | `CHECK > 0` | Importe pagado. |
| `litros` | `DECIMAL(12,3) UNSIGNED` | No | — | `CHECK > 0` | Litros repostados. |
| `combustible` | `ENUM` | No | — | `GASOLINA`, `DIÉSEL`, `GASES_Y_ALTERNATIVOS` | Combustible. |

Relación: `cliente_id` → `clientes.id`, `ON UPDATE RESTRICT`, `ON DELETE RESTRICT`. Esta tabla conserva el formato histórico de `PagoRepostaje` y no se mezcla con los cobros de tienda.

### `campanias_promocionales`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `codigo_campania` | `VARCHAR(30)` | No | — | `UNIQUE` | Código único. |
| `nombre` | `VARCHAR(100)` | No | — | — | Nombre. |
| `descripcion` | `VARCHAR(255)` | No | — | — | Descripción. |
| `fecha_inicio` | `DATE` | No | — | — | Inicio. |
| `fecha_fin` | `DATE` | No | — | — | Fin. |

`chk_campanias_fecha` exige que `fecha_fin` no sea anterior a `fecha_inicio`.

### `inscripciones_campania`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `campania_id` | `BIGINT UNSIGNED` | No | — | FK → `campanias_promocionales.id` | Campaña. |
| `cliente_id` | `BIGINT UNSIGNED` | No | — | FK → `clientes.id` | Cliente inscrito. |
| `fecha_inscripcion` | `DATE` | No | — | — | Fecha de inscripción. |

Relaciones con `ON UPDATE RESTRICT` y `ON DELETE CASCADE` en ambos casos. La combinación (`campania_id`, `cliente_id`) es única. No se exige tarjeta para inscribirse.

### `ventas_tienda`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `referencia_ticket` | `VARCHAR(50)` | No | — | `UNIQUE` | Referencia única en la empresa. |
| `estacion_id` | `BIGINT UNSIGNED` | No | — | FK → `estaciones.id` | Estación de la venta. |
| `empleado_id` | `BIGINT UNSIGNED` | No | — | FK → `empleados.id` | Empleado que registra. |
| `cliente_id` | `BIGINT UNSIGNED` | Sí | `NULL` | FK → `clientes.id` | Cliente, o `NULL` si es anónima. |
| `fecha_hora` | `DATETIME` | No | — | — | Fecha y hora. |
| `estado_cobro` | `ENUM` | No | `PENDIENTE` | `PENDIENTE`, `PARCIAL`, `PAGADA` | Estado calculado por los cobros. |

Relaciones: `estacion_id` y `empleado_id` con `ON DELETE RESTRICT`; `cliente_id` con `ON DELETE SET NULL`. Los triggers `trg_ventas_empleado_estacion_insert/update` exigen que el empleado pertenezca a la estación de la venta. El estado de cobro se recalcula con los triggers de `cobros_tienda`.

### `lineas_venta_tienda`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `venta_id` | `BIGINT UNSIGNED` | No | — | FK → `ventas_tienda.id` | Venta a la que pertenece. |
| `producto_id` | `BIGINT UNSIGNED` | No | — | FK → `productos.id` | Producto vendido. |
| `numero_orden` | `INT UNSIGNED` | No | — | `UNIQUE` con `venta_id` | Orden dentro del ticket. |
| `cantidad` | `DECIMAL(15,6) UNSIGNED` | No | — | `CHECK > 0` | Cantidad vendida; permite hasta seis decimales según la precisión del producto. |
| `precio_unitario` | `DECIMAL(12,2) UNSIGNED` | No | — | `CHECK > 0` | Precio realmente aplicado. |
| `importe` | `DECIMAL(12,2) UNSIGNED` | No | — | `CHECK > 0` | Importe resultante. |

Relaciones con `ON UPDATE RESTRICT` y `ON DELETE RESTRICT`. La combinación (`venta_id`, `numero_orden`) es única. El precio y el importe se guardan en la línea para que los cambios posteriores del catálogo no alteren tickets anteriores. Los triggers `trg_lineas_importe_calculado_insert/update` exigen que `importe` coincida con `ROUND(cantidad * precio_unitario, 2)`.

### `cobros_tienda`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `venta_id` | `BIGINT UNSIGNED` | No | — | FK → `ventas_tienda.id` | Venta cobrada. |
| `importe` | `DECIMAL(12,2) UNSIGNED` | No | — | `CHECK > 0` | Importe del cobro. |
| `fecha_hora` | `DATETIME` | No | — | — | Fecha y hora. |
| `medio_pago` | `ENUM` | No | — | `EFECTIVO`, `TARJETA`, `TRANSFERENCIA`, `OTRO` | Medio de pago. |

Relación: `venta_id` → `ventas_tienda.id`, `ON UPDATE RESTRICT`, `ON DELETE RESTRICT`. Los triggers `trg_cobros_no_superan_total_insert/update` impiden superar el total de la venta. Los triggers `trg_cobros_actualizar_estado_insert/update/delete` recalculan `ventas_tienda.estado_cobro` después de cada cambio.

### `devoluciones`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `linea_venta_id` | `BIGINT UNSIGNED` | No | — | FK → `lineas_venta_tienda.id` | Línea devuelta. |
| `cantidad` | `DECIMAL(15,6) UNSIGNED` | No | — | `CHECK > 0` | Cantidad devuelta; permite hasta seis decimales según la precisión del producto. |
| `motivo` | `VARCHAR(255)` | No | — | — | Motivo. |
| `fecha_hora` | `DATETIME` | No | — | — | Fecha y hora. |
| `empleado_id` | `BIGINT UNSIGNED` | No | — | FK → `empleados.id` | Empleado que acepta la devolución. |
| `importe_reintegrado` | `DECIMAL(12,2) UNSIGNED` | No | — | `CHECK >= 0` | Importe reintegrado. |
| `apta_para_reventa` | `BOOLEAN` | No | `FALSE` | — | Indica si vuelve a venderse. |

Relaciones con `ON UPDATE RESTRICT` y `ON DELETE RESTRICT`. Los triggers `trg_devoluciones_no_superan_linea_insert/update` comprueban que la venta esté pagada y que la cantidad y el importe acumulados no superen los de la línea. Los triggers `trg_devoluciones_empleado_estacion_insert/update` exigen que el empleado que acepta la devolución pertenezca a la estación de la venta.

### `incidencias`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `referencia` | `VARCHAR(50)` | No | — | `UNIQUE` | Referencia única. |
| `descripcion` | `VARCHAR(255)` | No | — | — | Descripción. |
| `fecha_hora_apertura` | `DATETIME` | No | — | — | Fecha y hora de apertura. |
| `estacion_id` | `BIGINT UNSIGNED` | No | — | FK → `estaciones.id` | Estación. |
| `responsable_id` | `BIGINT UNSIGNED` | Sí | `NULL` | FK → `empleados.id` | Responsable actual, si existe. |
| `estado` | `ENUM` | No | `ABIERTA` | `ABIERTA`, `EN_CURSO`, `RESUELTA` | Estado. |

Relaciones: `estacion_id` con `ON DELETE RESTRICT`; `responsable_id` con `ON DELETE SET NULL`. Los triggers `trg_incidencias_responsable_estacion_insert/update` exigen que el responsable pertenezca a la estación de la incidencia.

### `historial_precios`

| Columna | Tipo | Nulo | Predeterminado | Clave / restricción | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT UNSIGNED` | No | Auto incremento | PK | Identificador técnico. |
| `producto_id` | `BIGINT UNSIGNED` | No | — | FK → `productos.id` | Producto afectado. |
| `precio_anterior` | `DECIMAL(12,2) UNSIGNED` | No | — | — | Precio antes del cambio. |
| `precio_nuevo` | `DECIMAL(12,2) UNSIGNED` | No | — | — | Precio después del cambio. |
| `fecha_hora` | `DATETIME` | No | `CURRENT_TIMESTAMP` | — | Momento del cambio. |

Relación: `producto_id` → `productos.id`, `ON UPDATE RESTRICT`, `ON DELETE RESTRICT`. El trigger `trg_productos_historial_precio` inserta una fila solamente cuando cambia realmente el precio. La creación y los cambios de otros campos no generan historial.

## Combinaciones que no pueden repetirse

- (`estacion_id`, `numero_visible`) en `surtidores`.
- (`proveedor_id`, `producto_id`) en `acuerdos_suministro`.
- (`campania_id`, `cliente_id`) en `inscripciones_campania`.
- (`venta_id`, `numero_orden`) en `lineas_venta_tienda`.
- `estacion_id` en `fichas` y `cliente_id` en `tarjetas_fidelizacion`, para las relaciones 1:1.
- `asignacion_id` en cada tabla de condiciones específicas de función.

## Comportamiento ante modificaciones y borrados

- `RESTRICT`: impide borrar o modificar una fila si existen referencias que quedarían rotas. Se usa en estaciones, fichas, surtidores, tarjetas de fidelización, empleados, productos, proveedores, ventas, líneas y devoluciones.
- `SET NULL`: conserva la fila relacionada y elimina la referencia. Se usa en `empleados.supervisor_id`, `ventas_tienda.cliente_id` e `incidencias.responsable_id`.
- `CASCADE`: se usa en las tablas de condiciones específicas de función y en las inscripciones de campaña, donde la fila dependiente carece de sentido sin la principal.
- Las reglas que no pueden resolverse con una clave, un `CHECK` o una acción referencial se documentan en `REGLAS_NEGOCIO.md` y se abordan con triggers o con controles de la siguiente fase.
