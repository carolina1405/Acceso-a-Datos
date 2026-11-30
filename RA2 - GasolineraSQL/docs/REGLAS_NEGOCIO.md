# Reglas de negocio: garantizadas y pendientes

Este documento separa las reglas que ya quedan garantizadas por el esquema o los triggers de MySQL de las que necesitan controles de conjunto en la aplicación o en un trigger adicional. Incluye la propuesta de tratamiento de las pendientes y las evidencias disponibles.

## Estado de las comprobaciones

Evidencias actualizadas con la ejecución de Workbench del 30/11/2026 sobre una base recreada:

- `01_esquema.sql` y `02_triggers.sql` se ejecutaron después de crear de nuevo `gasolinera`. Se crearon tablas y triggers, y la FK `fk_tarjetas_cliente` quedó configurada con `ON DELETE RESTRICT`. En una ejecución previa sobre el esquema antiguo, la sustitución de esa FK en un solo `ALTER TABLE` falló con el error 1005/errno 121; la migración actual, separada en eliminación y creación condicional, terminó correctamente.
- El primer intento de ejecutar `03_datos.sql` sobre una base que ya tenía datos falló por el código `EST-001` duplicado y se revirtió con `ROLLBACK`. Después se recreó la base; la siguiente ejecución insertó los datos de ejemplo y terminó con `COMMIT`. No se debe ejecutar de nuevo sobre esa base con datos ya cargados.
- `04_comprobaciones.sql` se ejecutó sobre esa carga y llegó al final. Las consultas de integridad de las secciones 2.1–2.9 devolvieron 0 filas; las consultas informativas devolvieron registros.
- En la sección 8, el cambio de precio y el cambio de descripción se ejecutaron (`Changed: 1`), mientras que guardar el mismo precio no modificó filas (`Changed: 0`). La consulta de historial devolvió una fila para el producto probado. La transacción terminó con `ROLLBACK`. Los resultados numéricos de los SELECT escalares no aparecen en el Action Output compartido, por lo que todavía hay que confirmarlos en la cuadrícula de resultados; se esperan 1, 0 y 0 para cambio real, mismo precio y cambio solo de descripción.
- Las secciones 10 y 11 finalizaron y ejecutaron sus `ROLLBACK`; cada consulta de resultado devolvió una fila, pero sus valores no son visibles en el registro compartido. Quedan por confirmar visualmente que la creación inicial no añadió historial y que, tras el rollback, se restauraron el precio y el recuento previos.
- Sigue pendiente probar que un `DELETE` de un cliente con tarjeta asignada sea rechazado por la FK. Los casos deliberadamente inválidos del final del script están comentados y no se han probado todos individualmente. Las consultas de detección de inconsistencias verifican el estado de los datos, no que cada operación inválida sea rechazada.
- El código Java se compiló con JDK 21. También se ejecutó `DemoProductos`, que muestra la validación de cantidades de productos envasados y a granel y la conservación del precio aplicado en una línea. Las comprobaciones con archivos temporales documentadas anteriormente cubrieron nombres CSV con comas, comillas y saltos de línea, lectura del JSON actual y del formato heredado, y análisis del JSON generado; no se leyeron ni reescribieron los datos reales del proyecto.
- El esquema admite MySQL 8 o superior y MariaDB 10.4 o superior. El menú Java de esta fase sigue usando JSON; la persistencia JDBC está preparada, pero sus operaciones CRUD aún no están implementadas.

## Reglas garantizadas por restricciones de la base de datos

| Nº | Regla | Garantía | Evidencia |
|---|---|---|---|
| 1 | El código de estación no se repite. | `UNIQUE uq_estaciones_codigo`. | `01_esquema.sql`; error deliberado de código de estación duplicado en `04_comprobaciones.sql`. |
| 2 | Cada estación tiene como máximo una ficha. | `UNIQUE uq_fichas_estacion` sobre `fichas.estacion_id`. | `01_esquema.sql`. |
| 3 | El código de configuración de la ficha no se repite. | `UNIQUE uq_fichas_codigo`. | `01_esquema.sql`. |
| 4 | Una ficha no puede trasladarse a otra estación. | Trigger `trg_fichas_estacion_estable`. | `01_esquema.sql`. |
| 5 | El código de equipo de un surtidor es único en la empresa. | `UNIQUE uq_surtidores_codigo`. | `01_esquema.sql`; error deliberado de código repetido en otra estación. |
| 6 | Dos surtidores de la misma estación no comparten número visible. | `UNIQUE uq_surtidor_numero_en_estacion (estacion_id, numero_visible)`. | `01_esquema.sql`; error deliberado de número visible repetido. |
| 7 | Un surtidor pertenece siempre a una estación existente. | FK `surtidores.estacion_id` con `NOT NULL` y `ON DELETE RESTRICT`. | `01_esquema.sql`; error deliberado de estación inexistente. |
| 8 | El combustible y el estado del surtidor son valores válidos. | Columnas `ENUM`. | `01_esquema.sql`; datos de `03_datos.sql`. |
| 8a | No se puede retirar el último surtidor ni trasladarlo fuera de su estación. | Triggers `trg_surtidores_no_ultimo_delete` y `trg_surtidores_no_ultimo_update`. | `01_esquema.sql`; errores deliberados de borrado y traslado en `04_comprobaciones.sql`. |
| 9 | El número interno de empleado es único. | `UNIQUE uq_empleados_numero`. | `01_esquema.sql`; error deliberado de número interno duplicado. |
| 10 | El documento de identidad es único. | `UNIQUE uq_empleados_documento`. | `01_esquema.sql`. |
| 11 | Un empleado tiene como máximo un supervisor. | Una sola columna `empleados.supervisor_id` con FK autorreferente. | `01_esquema.sql`; consulta de supervisión en `04_comprobaciones.sql`. |
| 12 | Nadie puede supervisarse a sí mismo. | Triggers `trg_empleados_supervisor_insert/update`. | `01_esquema.sql`. |
| 13 | La fecha de fin de una función no es anterior a la de inicio. | `chk_asignaciones_fecha`. | `01_esquema.sql`. |
| 14 | No se solapan dos periodos de la misma función para el mismo empleado. | Triggers `trg_asignaciones_sin_solape_insert/update`. | `01_esquema.sql`; error deliberado de periodos solapados; historial de `EMP-005` en `03_datos.sql`. |
| 15 | Funciones distintas sí pueden simultanearse. | El trigger de solape solo compara el mismo `tipo`. | `03_datos.sql` (`EMP-001`, `EMP-003`, `EMP-004`); consulta de personal en `04_comprobaciones.sql`. |
| 16 | Cada periodo de función tiene una tabla de condiciones específicas. | `asignacion_id UNIQUE` y FK con `ON DELETE CASCADE` en las cuatro tablas. | `01_esquema.sql`; datos de `03_datos.sql`. |
| 17 | El código de cliente es único. | `UNIQUE uq_clientes_codigo`. | `01_esquema.sql`; error deliberado de cliente duplicado. |
| 18 | Todo cliente tiene teléfono o correo. | `chk_clientes_contacto`. | `01_esquema.sql`; datos con y sin cada medio en `03_datos.sql`. |
| 19 | La matrícula es opcional. | `clientes.matricula` admite `NULL`. | `01_esquema.sql`; datos de `03_datos.sql`. |
| 20 | El número de tarjeta es único. | `UNIQUE uq_tarjetas_numero`. | `01_esquema.sql`; error deliberado de tarjeta duplicada. |
| 21 | Un cliente tiene como máximo una tarjeta. | `UNIQUE uq_tarjetas_cliente`. | `01_esquema.sql`. |
| 22 | Una tarjeta puede estar sin titular. | `cliente_id` y `fecha_asignacion` admiten `NULL`. | `01_esquema.sql`; tarjetas `TAR-1003` y `TAR-1004` sin asignar en `03_datos.sql`. |
| 23 | Titular y fecha de asignación van juntos y la asignación no precede a la emisión. | `chk_tarjetas_asignacion`. | `01_esquema.sql`. |
| 24 | Una tarjeta ya asignada no se reasigna ni queda sin titular. | Trigger `trg_tarjetas_no_reasignar`. | `01_esquema.sql`; error deliberado de reasignación. |
| 24a | No se puede borrar un cliente que tenga una tarjeta asignada. | FK `fk_tarjetas_cliente` con `ON DELETE RESTRICT`; preserva la fecha de asignación y evita una tarjeta asignada sin titular. | `01_esquema.sql`; comportamiento aún no probado en Workbench. |
| 25 | La referencia comercial del producto es única. | `UNIQUE uq_productos_referencia`. | `01_esquema.sql`; error deliberado de producto duplicado. |
| 26 | El precio de venta es mayor que cero y está informado. | `NOT NULL` y `chk_productos_precio`. | `01_esquema.sql`. |
| 27 | La modalidad y el estado son valores válidos. | Columnas `ENUM`. | `01_esquema.sql`; datos de las dos modalidades en `03_datos.sql`. |
| 28 | La modalidad de un producto no cambia. | Trigger `trg_productos_modalidad_estable`. | `01_esquema.sql`; error deliberado de cambio de modalidad. |
| 29 | Cada producto tiene como máximo una fila de su subtipo. | `UNIQUE uq_productos_envasados_producto` y `uq_productos_granel_producto`. | `01_esquema.sql`. |
| 30 | La precisión de pesada está entre 0 y 6. | `chk_precision_pesada` y validación del constructor `ProductoGranel`. Las columnas de cantidad permiten hasta seis decimales. | `01_esquema.sql`; `ProductoGranel.java`. |
| 31 | El código de proveedor es único. | `UNIQUE uq_proveedores_codigo`. | `01_esquema.sql`; error deliberado de proveedor duplicado. |
| 32 | La identificación fiscal es única. | `UNIQUE uq_proveedores_fiscal`. | `01_esquema.sql`. |
| 33 | Todo proveedor tiene teléfono o correo. | `chk_proveedores_contacto`. | `01_esquema.sql`. |
| 34 | No se duplica un acuerdo proveedor-producto. | `UNIQUE uq_acuerdo_proveedor_producto`. | `01_esquema.sql`; error deliberado de acuerdo repetido. |
| 34a | No se puede eliminar ni trasladar el último acuerdo de un proveedor o producto. | Triggers `trg_acuerdos_no_ultimo_proveedor_delete`, `trg_acuerdos_no_ultimo_producto_delete` y `trg_acuerdos_no_ultimo_update`. | `01_esquema.sql`; error deliberado de traslado del último acuerdo en `04_comprobaciones.sql`. |
| 35 | El precio de compra y el plazo de entrega son positivos. | `chk_acuerdos_precio` y `chk_acuerdos_plazo`. | `01_esquema.sql`. |
| 36 | El código de campaña es único. | `UNIQUE uq_campanias_codigo`. | `01_esquema.sql`; error deliberado de campaña duplicada. |
| 37 | La fecha de fin de campaña no es anterior a la de inicio. | `chk_campanias_fecha`. | `01_esquema.sql`. |
| 38 | Un cliente no se inscribe dos veces en la misma campaña. | `UNIQUE uq_inscripcion_cliente_campania`. | `01_esquema.sql`; error deliberado de inscripción repetida. |
| 39 | La referencia de ticket es única en la empresa. | `UNIQUE uq_ventas_referencia`. | `01_esquema.sql`; error deliberado de ticket duplicado. |
| 40 | El empleado que registra la venta pertenece a la estación de la venta. | Triggers `trg_ventas_empleado_estacion_insert/update`. | `01_esquema.sql`; datos de `03_datos.sql`. |
| 41 | Una venta puede ser anónima. | `ventas_tienda.cliente_id` admite `NULL`. | `01_esquema.sql`; `TICKET-002` y `TICKET-005` sin cliente en `03_datos.sql`. |
| 42 | El número de orden no se repite dentro de un ticket. | `UNIQUE uq_linea_venta_orden (venta_id, numero_orden)`. | `01_esquema.sql`. |
| 43 | Cantidad, precio e importe de línea son positivos. | `chk_lineas_cantidad`, `chk_lineas_precio` y `chk_lineas_importe`. | `01_esquema.sql`. |
| 44 | El importe de la línea coincide con cantidad por precio, redondeado a dos decimales. | Triggers `trg_lineas_importe_calculado_insert/update`. | `01_esquema.sql`; error deliberado de importe incorrecto. |
| 45 | El precio aplicado en la línea no cambia al cambiar el catálogo. | `lineas_venta_tienda.precio_unitario` e `importe` son columnas propias. | `04_comprobaciones.sql`, sección 9; `DemoProductos`. |
| 46 | La suma de cobros no supera el total de la venta. | Triggers `trg_cobros_no_superan_total_insert/update`. | `01_esquema.sql`; error deliberado de cobro excesivo. |
| 47 | El estado de cobro se recalcula como `PENDIENTE`, `PARCIAL` o `PAGADA` según lo cobrado. | Triggers `trg_cobros_actualizar_estado_insert/update/delete`. | `01_esquema.sql`; estado inicial `PENDIENTE` y resultado `PAGADA` en `03_datos.sql` y `04_comprobaciones.sql` (sección 6). |
| 48 | Importe, fecha y medio de pago de un cobro son válidos. | `NOT NULL`, `chk_cobros_importe` y `ENUM medio_pago`. | `01_esquema.sql`; datos con varios medios en `03_datos.sql`. |
| 49 | Solo se devuelven líneas de una venta pagada. | Trigger `trg_devoluciones_no_superan_linea_insert/update`. | `01_esquema.sql`; devoluciones de `03_datos.sql` sobre ventas ya pagadas. |
| 50 | La cantidad devuelta acumulada no supera la comprada. | Trigger `trg_devoluciones_no_superan_linea_insert/update`. | `01_esquema.sql`; error deliberado de devolución excesiva. |
| 51 | El importe devuelto acumulado no supera el importe de la línea. | Trigger `trg_devoluciones_no_superan_linea_insert/update`. | `01_esquema.sql`; devoluciones sucesivas de `TICKET-003/2`. |
| 52 | El empleado que acepta la devolución pertenece a la estación de la venta. | Triggers `trg_devoluciones_empleado_estacion_insert/update`. | `01_esquema.sql`; error deliberado de empleado ajeno. |
| 53 | Una devolución no borra ni modifica la línea original. | Tabla independiente con FK `ON DELETE RESTRICT`. | `01_esquema.sql`; datos de `03_datos.sql`. |
| 54 | El reintegro se registra separado de los cobros. | Tabla `devoluciones` distinta de `cobros_tienda`. | `01_esquema.sql`. |
| 55 | La referencia de incidencia es única. | `UNIQUE uq_incidencias_referencia`. | `01_esquema.sql`; error deliberado de incidencia duplicada. |
| 56 | Una incidencia puede no tener responsable. | `incidencias.responsable_id` admite `NULL`. | `01_esquema.sql`; `INC-002` e `INC-005` sin responsable en `03_datos.sql`. |
| 57 | El responsable pertenece a la estación de la incidencia. | Triggers `trg_incidencias_responsable_estacion_insert/update`. | `01_esquema.sql`; error deliberado de responsable ajeno. |
| 58 | El estado de la incidencia es válido. | `ENUM estado`. | `01_esquema.sql`. |
| 59 | Un cambio real de precio genera una entrada de historial. | Trigger `trg_productos_historial_precio`. | `02_triggers.sql`; `04_comprobaciones.sql`, sección 8.1. |
| 60 | Guardar el mismo precio no genera historial. | El trigger compara `NEW` y `OLD`. | `02_triggers.sql`; `04_comprobaciones.sql`, sección 8.2. |
| 61 | Cambiar solo la descripción no genera historial. | El trigger solo reacciona al precio. | `02_triggers.sql`; `04_comprobaciones.sql`, sección 8.3. |
| 62 | La creación inicial no genera historial. | El trigger es `AFTER UPDATE`, no `AFTER INSERT`. | `02_triggers.sql`; `04_comprobaciones.sql`, sección 10. |
| 63 | El historial de un cambio deshecho desaparece con la transacción. | El trigger inserta en la misma transacción InnoDB. | `04_comprobaciones.sql`, sección 11. |

## Reglas pendientes de control adicional

| Nº | Regla | Situación actual | Propuesta de tratamiento | Evidencia o detección |
|---|---|---|---|---|
| P1 | Toda estación debe tener exactamente una ficha. | El `UNIQUE` garantiza como máximo una, pero permite crear una estación sin ficha. | Alta conjunta de estación y ficha en una transacción JDBC; si falla la ficha, `ROLLBACK`. | Consulta 2.1 de `04_comprobaciones.sql`; `Gasolinera.darDeAlta(...)` ya lo hace en Java. |
| P2 | Toda estación debe tener al menos un surtidor desde su alta. | No se puede borrar ni trasladar el último surtidor, pero se puede insertar una estación sin surtidor. | Crear estación, ficha y primer surtidor en la misma transacción. | Consulta 2.2 de `04_comprobaciones.sql`; `Gasolinera.darDeAlta(...)` exige el primer surtidor. |
| P3 | Todo proveedor debe suministrar al menos un producto. | La FK permite un proveedor sin acuerdos. Los triggers impiden eliminar o trasladar el último acuerdo. | Alta conjunta proveedor-primer acuerdo en una transacción. | Consulta 2.4 de `04_comprobaciones.sql`; `Proveedor.crearConPrimerAcuerdo(...)`. |
| P4 | Todo producto debe tener al menos un proveedor. | La FK permite un producto sin acuerdos. Los triggers impiden eliminar o trasladar el último acuerdo. | Alta conjunta producto-primer acuerdo en una transacción. | Consulta 2.3 de `04_comprobaciones.sql`; `AcuerdoSuministro`. |
| P5 | El `tipo` de una asignación debe coincidir con su tabla de condiciones específicas. | No hay FK del subtipo al tipo; se puede crear un cajero con fila de expendedor. | Trigger `BEFORE INSERT/UPDATE` que compruebe el `tipo`, o control en el repositorio JDBC. | Consulta 2.6 de `04_comprobaciones.sql`. |
| P6 | La modalidad del producto debe coincidir con su tabla de subtipo. | Se puede crear un producto `ENVASADO` sin fila en `productos_envasados`. | Trigger que exija la fila del subtipo correcto; alternativa: alta conjunta en el repositorio. | Consulta 2.5 de `04_comprobaciones.sql`. |
| P7 | Una venta registrada debe tener al menos una línea. | Se puede insertar una venta sin líneas. | Insertar venta y líneas en una transacción; no confirmar hasta tener al menos una línea. | Consulta 2.7 de `04_comprobaciones.sql`; `VentaTienda` exige líneas en Java. |
| P8 | La cantidad debe respetar la modalidad: entera para envasado y precisión de pesada para granel. | Java lo valida; SQL solo comprueba `cantidad > 0`. Las columnas permiten seis decimales, igual que la precisión máxima admitida, pero no verifican la modalidad. | Validar en Java antes del `INSERT` y añadir un trigger que consulte la modalidad y la precisión del producto. | `ProductoEnvasado`, `ProductoGranel` y `DemoProductos`; limitación documentada. |
| P9 | El importe de cada devolución debe calcularse con el precio original y el redondeo que impida reintegrar de más. | El SQL guarda el importe y comprueba el acumulado, pero no verifica la fórmula exacta de cada fila. | Calcular en Java con el precio de la línea y redondeo `HALF_UP`; en JDBC, bloquear la línea con `SELECT ... FOR UPDATE` y comprobar el acumulado antes de insertar. | `LineaVentaTienda.registrarDevolucion(...)`; devoluciones sucesivas de `TICKET-003/2`. |
| P10 | La cantidad devuelta debe respetar la modalidad y la precisión de pesada. | Java lo valida; SQL comprueba el total pero no la granularidad de cada devolución. Las columnas permiten hasta seis decimales. | Validar con la subclase del producto antes de insertar; opcionalmente, trigger con la precisión de `productos_granel`. | `Devolucion` y `LineaVentaTienda`; `03_datos.sql` usa 0,250 kg en un producto de precisión 3. |
| P11 | La supervisión no puede formar ciclos. | Los triggers solo impiden la autosupervisión directa. | Recorrer la cadena de supervisores en Java/JDBC antes de actualizar `supervisor_id`; si se llega al empleado, rechazar la operación. | Consulta de supervisión en `04_comprobaciones.sql`; `Empleado.cambiarSupervisor(...)`. |
| P12 | Un empleado no cambia de estación mientras tiene incidencias a cargo. | El esquema no lo impide; las ventas antiguas conservan su estación. | Comprobar en la operación JDBC de cambio de estación y rechazar si hay incidencias con `responsable_id`; desasignarlas antes. | `Empleado.cambiarEstacion(...)`; documentado en `CONTEXT.md`. |
| P13 | El número interno de empleado debe corresponder entre Java (`int`) y SQL (`VARCHAR`). | Java usa `int`; SQL admite códigos como `EMP-001`. | Convertir en la capa JDBC: formatear al escribir y extraer la parte numérica al leer, o conservar una propiedad de código completa. | `Empleado.numeroInterno`; `empleados.numero_interno`. |
| P14 | Las entradas del historial de precios no se editan ni se borran desde la aplicación. | No hay trigger que lo impida; el alcance de la Fase 1 solo exige no ofrecer operaciones ordinarias. | No implementar operaciones de escritura sobre `historial_precios`; si se desea reforzar, trigger que rechace `UPDATE` y `DELETE`. | `02_triggers.sql`; alcance del enunciado. |
| P15 | Los productos retirados conservan al menos su último acuerdo. | Se impide borrar o trasladar el último acuerdo, pero no se impide retirar un producto sin acuerdo si se creó mal. | Reutilizar el alta conjunta de producto y acuerdo y mantener el acuerdo al cambiar el estado a `RETIRADO`. | Triggers de acuerdos; datos de `GRAN-FRUTOS-1` retirado con acuerdo en `03_datos.sql`. |

Las referencias a errores deliberados en la columna «Evidencia» identifican bloques comentados de prueba, no resultados ya observados. Solo están verificadas las ejecuciones explícitamente descritas arriba.

## Evidencias de comportamiento en los datos de ejemplo

`03_datos.sql` incluye los casos que exige el enunciado:

- Cinco estaciones, cada una con ficha y con uno o dos surtidores.
- Clientes con tarjeta (`1001`, `1002`, `1005`), sin tarjeta (`1003`, `1004`) y tarjetas sin asignar (`TAR-1003`, `TAR-1004`).
- Personal sin supervisor (`EMP-001`), con supervisor (`EMP-002`, `EMP-003`, `EMP-004`, `EMP-005`, `EMP-006`) y un supervisor con varios subordinados (`EMP-001` supervisa a `EMP-002` y `EMP-004`; `EMP-004` supervisa a `EMP-005` y `EMP-006`).
- Empleado con varias funciones simultáneas (`EMP-001`, `EMP-003`, `EMP-004`), empleado sin funciones (`EMP-006`) y empleado que recupera una función (`EMP-005`, expendedor hasta 2024 y de nuevo desde 2025).
- Productos envasados y a granel, con líneas de cantidad entera y decimal.
- Proveedor con varios productos (`PROV-001`, `PROV-003`) y producto con varios proveedores (`ENV-AGUA-500`, `GRAN-NUECES-1`), sin proveedores ni productos aislados.
- Campaña sin inscritos (`CAM-002`), cliente sin campañas (`1004`) e inscripciones múltiples en ambos sentidos.
- Incidencia sin asignar (`INC-002`, `INC-005`), empleado sin incidencias (`EMP-006`) y empleado responsable de varias (`EMP-004`).
- Ventas anónimas (`TICKET-002`, `TICKET-005`), tickets con varias líneas y ventas cobradas con más de un pago (`TICKET-001`, `TICKET-003`, `TICKET-005`).
- Devoluciones parciales sucesivas en `TICKET-001/1` y `TICKET-003/2`, sin superar cantidad ni importe.
- Bloques de prueba para cambio de precio, mismo precio, cambio de descripción, venta anterior con precio intacto y rollback del historial en `04_comprobaciones.sql`; la versión actual se ejecutó en Workbench el 30/11/2026 y los resultados escalares, aunque disponibles, no se muestran con sus valores en el registro compartido.
- Intentos comentados de referencias duplicadas, asociaciones repetidas y referencias inexistentes al final de `04_comprobaciones.sql`; no se han ejecutado individualmente.

## Limitaciones que no se ocultan

- La regla de devoluciones acumuladas se comprueba en el trigger, pero la fórmula exacta del importe de cada devolución y la precisión de la modalidad quedan para la capa Java/JDBC (P9 y P10). Las columnas SQL y `ProductoGranel` ya comparten un máximo de seis decimales.
- La existencia obligatoria de ficha, surtidor, proveedor y línea de venta no se puede garantizar con una FK; se resolverá con transacciones (P1, P2, P3, P4 y P7).
- Los ciclos de supervisión y el cambio de estación con incidencias requieren lógica de aplicación (P11 y P12).
- La migración `ON DELETE RESTRICT` y la versión actual de `04_comprobaciones.sql` ya se ejecutaron en Workbench; queda pendiente probar el rechazo del borrado de un cliente asignado y ejecutar individualmente los bloques de error comentados.
