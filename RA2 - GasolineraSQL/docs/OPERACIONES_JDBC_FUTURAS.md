# Tres operaciones JDBC previstas para la fase siguiente

Estas operaciones no están implementadas en la Fase 1. Se describen para preparar la capa de persistencia MySQL. Todas usan `PreparedStatement`, try-with-resources y transacciones cuando modifican varias filas.

## 1. Registrar una venta de tienda con líneas y cobros

**Objetivo:** guardar una venta completa de forma atómica, con sus líneas y los cobros recibidos.

**Datos de entrada:**

- `referenciaTicket` (`String`): referencia única del ticket.
- `estacionId` (`long`): estación donde se realiza la venta.
- `empleadoId` (`long`): empleado que registra la venta.
- `clienteId` (`Long`, opcional): cliente identificado; `null` para una compra anónima.
- `fechaHora` (`LocalDateTime`).
- Líneas: para cada una, `productoId`, `numeroOrden`, `cantidad` y, si se conoce, el `precioUnitario` aplicado. El precio se toma del catálogo en el momento de la venta y se guarda en la línea.
- Cobros: para cada uno, `importe`, `fechaHora` y `medioPago`.

**Reglas que debe respetar:**

1. El ticket no puede repetirse (`uq_ventas_referencia`).
2. La venta debe tener al menos una línea.
3. El empleado debe pertenecer a la estación de la venta (`trg_ventas_empleado_estacion_insert`).
4. El cliente, si existe, debe estar registrado.
5. Cada producto debe existir y estar `ACTIVO` para una venta nueva.
6. La cantidad debe ser entera y positiva para un producto `ENVASADO`, y respetar la precisión de pesada para uno `GRANEL`.
7. El número de orden no puede repetirse dentro del ticket (`uq_linea_venta_orden`).
8. El precio unitario debe ser mayor que cero y el importe debe coincidir con `ROUND(cantidad * precioUnitario, 2)` (`trg_lineas_importe_calculado_insert`).
9. La suma de los cobros no puede superar el total de la venta (`trg_cobros_no_superan_total_insert`).
10. El estado de cobro se calcula con los triggers: `PENDIENTE` si no hay cobros, `PARCIAL` si la suma es menor que el total y `PAGADA` si coincide.
11. Si falla cualquier paso, se deshace toda la operación con `ROLLBACK`.

**Esquema de implementación:**

```text
connection.setAutoCommit(false)
  INSERT INTO ventas_tienda (...) VALUES (...)  -> generar id
  por cada línea:
      consultar productos (modalidad, precio, estado)
      validar cantidad y calcular importe
      INSERT INTO lineas_venta_tienda (...)
  por cada cobro:
      INSERT INTO cobros_tienda (...)
  connection.commit()
catch -> connection.rollback()
```

## 2. Registrar una devolución parcial o total

**Objetivo:** registrar el reintegro de una línea de una venta ya pagada, calculando el importe con el precio original y controlando las devoluciones anteriores.

**Datos de entrada:**

- `lineaVentaId` (`long`): línea concreta que se devuelve.
- `cantidad` (`BigDecimal`): cantidad devuelta.
- `motivo` (`String`).
- `fechaHora` (`LocalDateTime`).
- `empleadoId` (`long`): empleado que acepta la devolución.
- `aptaParaReventa` (`boolean`).

**Reglas que debe respetar:**

1. La línea debe existir y pertenecer a una venta con estado `PAGADA`.
2. El empleado debe pertenecer a la estación de la venta.
3. La cantidad debe ser positiva y respetar la modalidad: entera para envasado y compatible con la precisión de pesada para granel.
4. La suma de cantidades ya devueltas más la nueva no puede superar la cantidad comprada.
5. El importe se calcula como `ROUND(cantidad * precio_unitario_de_la_línea, 2)`; se usa el precio guardado en la línea, no el precio vigente del catálogo.
6. La suma de importes ya reintegrados más el nuevo no puede superar el importe de la línea.
7. La devolución no modifica la línea original ni los cobros de la venta.
8. La operación debe bloquear la línea con `SELECT ... FOR UPDATE` para que dos devoluciones simultáneas no superen el acumulado.
9. Si falla cualquier comprobación, se deshace la transacción.

**Esquema de implementación:**

```text
connection.setAutoCommit(false)
  SELECT l.cantidad, l.precio_unitario, l.importe, v.estado_cobro, v.estacion_id
    FROM lineas_venta_tienda l
    JOIN ventas_tienda v ON v.id = l.venta_id
   WHERE l.id = ? FOR UPDATE
  comprobar estado PAGADA y estación del empleado
  SELECT COALESCE(SUM(cantidad),0), COALESCE(SUM(importe_reintegrado),0)
    FROM devoluciones WHERE linea_venta_id = ?
  validar acumulados y calcular importe
  INSERT INTO devoluciones (...)
  connection.commit()
catch -> connection.rollback()
```

## 3. Cambiar el precio de un producto y consultar su historial

**Objetivo:** actualizar el precio vigente de un producto y consultar las entradas generadas por el trigger de MySQL.

**Datos de entrada:**

- `productoId` (`long`).
- `precioNuevo` (`BigDecimal`): debe ser mayor que cero.
- Filtro de consulta: `productoId` y, opcionalmente, rango de fechas.

**Reglas que debe respetar:**

1. El producto debe existir.
2. El precio nuevo debe ser mayor que cero (`chk_productos_precio`).
3. El precio anterior y el nuevo deben ser distintos; guardar el mismo precio no debe generar historial.
4. El cambio de precio no debe modificar la modalidad del producto (`trg_productos_modalidad_estable`).
5. El registro del historial lo crea exclusivamente el trigger `trg_productos_historial_precio`; Java no inserta en `historial_precios`.
6. La actualización y la consulta posterior deben ejecutarse en la misma conexión. Si se consulta dentro de la transacción, se ve la entrada; si se deshace, la entrada desaparece.
7. La consulta es de solo lectura y ordena por `fecha_hora` e `id`.
8. La aplicación no ofrece operaciones ordinarias para editar o borrar las entradas del historial.

**Esquema de implementación:**

```text
connection.setAutoCommit(false)
  UPDATE productos SET precio_venta_vigente = ? WHERE id = ?
  si no se actualiza ninguna fila -> error
  SELECT id, producto_id, precio_anterior, precio_nuevo, fecha_hora
    FROM historial_precios
   WHERE producto_id = ?
   ORDER BY fecha_hora, id
  connection.commit()
```

La consulta del historial también puede exponerse como operación independiente de solo lectura, sin transacción de escritura, para revisar los cambios confirmados.

## Consideraciones comunes

- Todas las operaciones usan las variables de entorno `GASOLINERA_MYSQL_URL`, `GASOLINERA_MYSQL_USER` y `GASOLINERA_MYSQL_PASSWORD`.
- Las claves se obtienen con `getGeneratedKeys()` y se usan para relacionar las filas insertadas.
- Las fechas se convierten con `java.sql.Date` o `java.sql.Timestamp`.
- Los importes y cantidades se leen y escriben como `BigDecimal`.
- Las excepciones `SQLException` se tratan de forma específica y se registran; la transacción se deshace antes de propagar el error.
- Ninguna de estas operaciones modifica las alternativas CSV y JSON.
