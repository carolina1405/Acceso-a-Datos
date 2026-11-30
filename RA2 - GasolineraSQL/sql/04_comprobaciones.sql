USE gasolinera;

-- ============================================================
-- 1. Integridad estructural: recuento de filas cargadas.
-- Resultado esperado: todos los recuentos son mayores que cero.
-- ============================================================
SELECT COUNT(*) AS estaciones FROM estaciones;
SELECT COUNT(*) AS fichas FROM fichas;
SELECT COUNT(*) AS surtidores FROM surtidores;
SELECT COUNT(*) AS clientes FROM clientes;
SELECT COUNT(*) AS tarjetas FROM tarjetas_fidelizacion;
SELECT COUNT(*) AS empleados FROM empleados;
SELECT COUNT(*) AS asignaciones_funciones FROM asignaciones_funciones;
SELECT COUNT(*) AS productos FROM productos;
SELECT COUNT(*) AS proveedores FROM proveedores;
SELECT COUNT(*) AS acuerdos FROM acuerdos_suministro;
SELECT COUNT(*) AS campanias FROM campanias_promocionales;
SELECT COUNT(*) AS inscripciones FROM inscripciones_campania;
SELECT COUNT(*) AS ventas FROM ventas_tienda;
SELECT COUNT(*) AS lineas FROM lineas_venta_tienda;
SELECT COUNT(*) AS cobros FROM cobros_tienda;
SELECT COUNT(*) AS devoluciones FROM devoluciones;
SELECT COUNT(*) AS incidencias FROM incidencias;
SELECT COUNT(*) AS historial_precios FROM historial_precios;

-- ============================================================
-- 2. Reglas de conjunto que deben devolver 0 filas.
-- Estas consultas localizan datos que incumplirían el diseño.
-- ============================================================

-- 2.1. Cada estación debe tener exactamente una ficha.
SELECT e.codigo_estacion, COUNT(f.id) AS fichas
FROM estaciones e
LEFT JOIN fichas f ON f.estacion_id = e.id
GROUP BY e.id, e.codigo_estacion
HAVING COUNT(f.id) <> 1;

-- 2.2. Cada estación debe tener al menos un surtidor.
SELECT e.codigo_estacion, COUNT(s.id) AS surtidores
FROM estaciones e
LEFT JOIN surtidores s ON s.estacion_id = e.id
GROUP BY e.id, e.codigo_estacion
HAVING COUNT(s.id) = 0;

-- 2.3. Cada producto debe tener al menos un proveedor.
SELECT p.referencia_comercial
FROM productos p
LEFT JOIN acuerdos_suministro a ON a.producto_id = p.id
WHERE a.id IS NULL;

-- 2.4. Cada proveedor debe suministrar al menos un producto.
SELECT pr.codigo_proveedor
FROM proveedores pr
LEFT JOIN acuerdos_suministro a ON a.proveedor_id = pr.id
WHERE a.id IS NULL;

-- 2.5. La modalidad del producto debe coincidir con su tabla específica.
SELECT p.referencia_comercial, p.modalidad
FROM productos p
LEFT JOIN productos_envasados pe ON pe.producto_id = p.id
LEFT JOIN productos_granel pg ON pg.producto_id = p.id
WHERE (p.modalidad = 'ENVASADO' AND (pe.id IS NULL OR pg.id IS NOT NULL))
   OR (p.modalidad = 'GRANEL' AND (pg.id IS NULL OR pe.id IS NOT NULL));

-- 2.6. Cada periodo de función debe tener una única tabla específica
--      y del tipo correcto.
SELECT af.id, af.tipo
FROM asignaciones_funciones af
LEFT JOIN asignaciones_cajero ac ON ac.asignacion_id = af.id
LEFT JOIN asignaciones_expendedor ae ON ae.asignacion_id = af.id
LEFT JOIN asignaciones_responsable_tienda ar ON ar.asignacion_id = af.id
LEFT JOIN asignaciones_jefe_estacion aj ON aj.asignacion_id = af.id
WHERE (af.tipo = 'CAJERO'
       AND (ac.id IS NULL OR ae.id IS NOT NULL OR ar.id IS NOT NULL OR aj.id IS NOT NULL))
   OR (af.tipo = 'EXPENDEDOR'
       AND (ae.id IS NULL OR ac.id IS NOT NULL OR ar.id IS NOT NULL OR aj.id IS NOT NULL))
   OR (af.tipo = 'RESPONSABLE_TIENDA'
       AND (ar.id IS NULL OR ac.id IS NOT NULL OR ae.id IS NOT NULL OR aj.id IS NOT NULL))
   OR (af.tipo = 'JEFE_ESTACION'
       AND (aj.id IS NULL OR ac.id IS NOT NULL OR ae.id IS NOT NULL OR ar.id IS NOT NULL));

-- 2.7. Toda venta registrada debe tener al menos una línea.
SELECT v.referencia_ticket
FROM ventas_tienda v
LEFT JOIN lineas_venta_tienda l ON l.venta_id = v.id
WHERE l.id IS NULL;

-- 2.8. Los cobros de una venta no pueden superar su total.
SELECT v.referencia_ticket,
       (SELECT COALESCE(SUM(l.importe), 0)
        FROM lineas_venta_tienda l WHERE l.venta_id = v.id) AS total,
       (SELECT COALESCE(SUM(c.importe), 0)
        FROM cobros_tienda c WHERE c.venta_id = v.id) AS cobrado
FROM ventas_tienda v
HAVING cobrado > total;

-- 2.9. Las devoluciones acumuladas no pueden superar la línea.
SELECT v.referencia_ticket, l.numero_orden, l.cantidad, l.importe,
       COALESCE(SUM(d.cantidad), 0) AS cantidad_devuelta,
       COALESCE(SUM(d.importe_reintegrado), 0) AS importe_devuelto
FROM lineas_venta_tienda l
JOIN ventas_tienda v ON v.id = l.venta_id
LEFT JOIN devoluciones d ON d.linea_venta_id = l.id
GROUP BY l.id, v.referencia_ticket, l.numero_orden, l.cantidad, l.importe
HAVING cantidad_devuelta > l.cantidad OR importe_devuelto > l.importe;

-- ============================================================
-- 3. Clientes con y sin tarjeta, y tarjetas sin asignar.
-- ============================================================
SELECT c.codigo_cliente, c.nombre,
       COALESCE(t.numero_tarjeta, 'SIN TARJETA') AS tarjeta
FROM clientes c
LEFT JOIN tarjetas_fidelizacion t ON t.cliente_id = c.id
ORDER BY c.codigo_cliente;

SELECT numero_tarjeta, fecha_emision
FROM tarjetas_fidelizacion
WHERE cliente_id IS NULL
ORDER BY numero_tarjeta;

-- ============================================================
-- 4. Personal: funciones simultáneas, empleado sin funciones,
--    supervisión y recuperación de una función finalizada.
-- ============================================================
SELECT e.numero_interno, e.nombre, af.tipo,
       af.fecha_inicio, af.fecha_fin
FROM empleados e
LEFT JOIN asignaciones_funciones af ON af.empleado_id = e.id
ORDER BY e.numero_interno, af.tipo, af.fecha_inicio;

SELECT e.numero_interno, e.nombre, s.numero_interno AS supervisor
FROM empleados e
LEFT JOIN empleados s ON s.id = e.supervisor_id
ORDER BY e.numero_interno;

SELECT e.numero_interno, e.nombre, COUNT(i.id) AS incidencias_responsable
FROM empleados e
LEFT JOIN incidencias i ON i.responsable_id = e.id
GROUP BY e.id, e.numero_interno, e.nombre
ORDER BY e.numero_interno;

-- ============================================================
-- 5. Incidencias sin asignar y con responsable.
-- ============================================================
SELECT referencia, descripcion, estado
FROM incidencias
WHERE responsable_id IS NULL
ORDER BY referencia;

SELECT i.referencia, e.numero_interno AS responsable
FROM incidencias i
JOIN empleados e ON e.id = i.responsable_id
ORDER BY e.numero_interno, i.referencia;

-- ============================================================
-- 6. Cobros parciales y estado final de cada venta.
-- Resultado esperado: las ventas de ejemplo quedan PAGADA.
-- ============================================================
SELECT v.referencia_ticket,
       (SELECT COALESCE(SUM(l.importe), 0)
        FROM lineas_venta_tienda l WHERE l.venta_id = v.id) AS total,
       (SELECT COALESCE(SUM(c.importe), 0)
        FROM cobros_tienda c WHERE c.venta_id = v.id) AS cobrado,
       v.estado_cobro
FROM ventas_tienda v
ORDER BY v.referencia_ticket;

-- ============================================================
-- 7. Devoluciones acumuladas por línea.
-- Resultado esperado: TICKET-001/1 tiene dos devoluciones de 1
-- unidad; TICKET-003/2 tiene dos devoluciones parciales de 0,250 kg
-- y no supera la cantidad ni el importe de la línea.
-- ============================================================
SELECT v.referencia_ticket, l.numero_orden, l.cantidad,
       l.importe, COALESCE(SUM(d.cantidad), 0) AS cantidad_devuelta,
       COALESCE(SUM(d.importe_reintegrado), 0) AS importe_devuelto
FROM lineas_venta_tienda l
JOIN ventas_tienda v ON v.id = l.venta_id
LEFT JOIN devoluciones d ON d.linea_venta_id = l.id
GROUP BY l.id, v.referencia_ticket, l.numero_orden,
         l.cantidad, l.importe
ORDER BY v.referencia_ticket, l.numero_orden;

-- ============================================================
-- 8. Trigger de historial de precios.
-- Los cambios de prueba quedan dentro de una transacción y se revierten
-- después de la sección 9 para poder repetir este script sin alterar datos.
-- ============================================================
START TRANSACTION;
SET @producto_id := (SELECT id FROM productos
                     WHERE referencia_comercial='ENV-AGUA-500');
SET @precio_anterior_prueba := (SELECT precio_venta_vigente FROM productos
                                WHERE id=@producto_id);
SET @precio_nuevo_prueba := IF(@precio_anterior_prueba = 1.30, 1.31, 1.30);
SET @historico_antes := (SELECT COUNT(*) FROM historial_precios
                         WHERE producto_id=@producto_id);

-- 8.1. Cambio real de precio: debe generar una entrada.
UPDATE productos
SET precio_venta_vigente=@precio_nuevo_prueba
WHERE id=@producto_id;

SET @historico_despues_cambio := (SELECT COUNT(*) FROM historial_precios
                                   WHERE producto_id=@producto_id);
SELECT @historico_despues_cambio - @historico_antes
       AS nuevas_entradas_despues_cambio_real;

-- 8.2. Guardar el mismo precio no debe generar una entrada.
UPDATE productos
SET precio_venta_vigente=@precio_nuevo_prueba
WHERE id=@producto_id;

SET @historico_despues_mismo_precio := (SELECT COUNT(*) FROM historial_precios
                                         WHERE producto_id=@producto_id);
SELECT @historico_despues_mismo_precio - @historico_despues_cambio
       AS nuevas_entradas_mismo_precio;

-- 8.3. Cambiar solo la descripción no debe generar una entrada.
UPDATE productos
SET descripcion=IF(descripcion='Agua mineral 500 ml actualizada',
                   'Agua mineral 500 ml prueba temporal',
                   'Agua mineral 500 ml actualizada')
WHERE id=@producto_id;

SET @historico_despues_descripcion := (SELECT COUNT(*) FROM historial_precios
                                        WHERE producto_id=@producto_id);
SELECT @historico_despues_descripcion - @historico_despues_mismo_precio
       AS nuevas_entradas_cambio_descripcion;

-- 8.4. Estado final del producto y de su historial.
SELECT precio_venta_vigente, descripcion
FROM productos
WHERE id=@producto_id;

SELECT id, producto_id, precio_anterior, precio_nuevo, fecha_hora
FROM historial_precios
WHERE producto_id=@producto_id
ORDER BY id;

-- ============================================================
-- 9. Una venta anterior conserva el precio unitario aplicado
--    aunque el catálogo haya cambiado después.
-- Resultado esperado: conserva_precio_original=1 en las líneas
-- de ENV-AGUA-500.
-- ============================================================
SELECT v.referencia_ticket, l.numero_orden,
       l.precio_unitario AS precio_aplicado,
       p.precio_venta_vigente AS precio_catalogo_actual,
       (l.precio_unitario <> p.precio_venta_vigente) AS conserva_precio_original
FROM lineas_venta_tienda l
JOIN ventas_tienda v ON v.id=l.venta_id
JOIN productos p ON p.id=l.producto_id
WHERE p.referencia_comercial='ENV-AGUA-500'
ORDER BY v.referencia_ticket, l.numero_orden;

ROLLBACK;

-- ============================================================
-- 10. La creación inicial de un producto no genera historial.
-- Resultado esperado: historial_creacion=0.
-- ============================================================
START TRANSACTION;
INSERT INTO productos
    (referencia_comercial, descripcion, precio_venta_vigente, modalidad, estado)
VALUES
    ('ENV-PRUEBA-001', 'Producto de prueba', 1.00, 'ENVASADO', 'ACTIVO');
SET @producto_prueba := LAST_INSERT_ID();
SELECT COUNT(*) AS historial_creacion
FROM historial_precios
WHERE producto_id=@producto_prueba;
ROLLBACK;

-- ============================================================
-- 11. Transacción y rollback: el historial desaparece con el
--     cambio de precio deshecho.
-- Resultado esperado: entradas_dentro_transaccion = antes + 1;
-- entradas_despues_rollback = entradas_antes_rollback.
-- ============================================================
START TRANSACTION;
SET @historico_antes_rollback := (SELECT COUNT(*) FROM historial_precios
                                   WHERE producto_id=@producto_id);
SET @precio_transaccion := IF(@precio_nuevo_prueba = 9.99, 9.98, 9.99);
UPDATE productos
SET precio_venta_vigente=@precio_transaccion
WHERE id=@producto_id;
SELECT @historico_antes_rollback AS entradas_antes_rollback;
SELECT COUNT(*) AS entradas_dentro_transaccion
FROM historial_precios
WHERE producto_id=@producto_id;
ROLLBACK;

SELECT precio_venta_vigente
FROM productos
WHERE id=@producto_id;
SELECT COUNT(*) AS entradas_despues_rollback
FROM historial_precios
WHERE producto_id=@producto_id;

-- ============================================================
-- 12. Errores deliberados.
-- Ejecutar cada bloque por separado. Todos deben fallar.
-- Se dejan comentados para que la preparación inicial no se
-- interrumpa.
-- ============================================================

-- ERROR ESPERADO: código de cliente duplicado.
-- INSERT INTO clientes (codigo_cliente,nombre,telefono,email,matricula)
-- VALUES (1001,'Cliente Duplicado','600999999',NULL,NULL);

-- ERROR ESPERADO: referencia de ticket duplicada.
-- INSERT INTO ventas_tienda
-- (referencia_ticket,estacion_id,empleado_id,cliente_id,fecha_hora)
-- VALUES ('TICKET-001',
--     (SELECT id FROM estaciones WHERE codigo_estacion='EST-001'),
--     (SELECT id FROM empleados WHERE numero_interno='EMP-003'),
--     NULL,'2026-11-01 12:00:00');

-- ERROR ESPERADO: referencia inexistente de estación.
-- INSERT INTO surtidores
-- (estacion_id,codigo_equipo,numero_visible,combustible,estado)
-- VALUES (999999,'SUR-INEXISTENTE',99,'GASOLINA','OPERATIVO');

-- ERROR ESPERADO: número visible repetido dentro de la misma estación.
-- INSERT INTO surtidores
-- (estacion_id,codigo_equipo,numero_visible,combustible,estado)
-- VALUES ((SELECT id FROM estaciones WHERE codigo_estacion='EST-001'),
--         'SUR-DUP',1,'GASOLINA','OPERATIVO');

-- ERROR ESPERADO: código de equipo repetido en otra estación.
-- INSERT INTO surtidores
-- (estacion_id,codigo_equipo,numero_visible,combustible,estado)
-- VALUES ((SELECT id FROM estaciones WHERE codigo_estacion='EST-002'),
--         'SUR-001',99,'GASOLINA','OPERATIVO');

-- ERROR ESPERADO: asociación de campaña y cliente repetida.
-- INSERT INTO inscripciones_campania (campania_id,cliente_id,fecha_inscripcion)
-- VALUES ((SELECT id FROM campanias_promocionales WHERE codigo_campania='CAM-001'),
--         (SELECT id FROM clientes WHERE codigo_cliente=1001),'2026-11-01');

-- ERROR ESPERADO: acuerdo repetido entre el mismo proveedor y producto.
-- INSERT INTO acuerdos_suministro
-- (proveedor_id,producto_id,referencia_proveedor,precio_compra,plazo_entrega_dias)
-- VALUES ((SELECT id FROM proveedores WHERE codigo_proveedor='PROV-001'),
--         (SELECT id FROM productos WHERE referencia_comercial='ENV-AGUA-500'),
--         'AGUA-500-P1-BIS',0.74,2);

-- ERROR ESPERADO: periodos solapados de una misma función.
-- INSERT INTO asignaciones_funciones
-- (empleado_id,tipo,fecha_inicio,fecha_fin)
-- VALUES ((SELECT id FROM empleados WHERE numero_interno='EMP-001'),
--         'JEFE_ESTACION','2025-01-01',NULL);

-- ERROR ESPERADO: cobro superior al total de la venta.
-- INSERT INTO cobros_tienda (venta_id,importe,fecha_hora,medio_pago)
-- VALUES ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-001'),
--         999.99,'2026-11-01 12:00:00','EFECTIVO');

-- ERROR ESPERADO: devolución superior a la cantidad comprada.
-- INSERT INTO devoluciones
-- (linea_venta_id,cantidad,motivo,fecha_hora,empleado_id,importe_reintegrado,apta_para_reventa)
-- VALUES ((SELECT l.id FROM lineas_venta_tienda l
--          JOIN ventas_tienda v ON v.id=l.venta_id
--          WHERE v.referencia_ticket='TICKET-001' AND l.numero_orden=1),
--         99.000,'Cantidad excesiva','2026-11-01 12:00:00',
--         (SELECT id FROM empleados WHERE numero_interno='EMP-003'),99.00,TRUE);

-- ERROR ESPERADO: devolución aceptada por un empleado de otra estación.
-- Se usa TICKET-003/2, que todavía tiene cantidad disponible, para que el
-- primer control que falle sea el de adscripción del empleado.
-- INSERT INTO devoluciones
-- (linea_venta_id,cantidad,motivo,fecha_hora,empleado_id,importe_reintegrado,apta_para_reventa)
-- VALUES ((SELECT l.id FROM lineas_venta_tienda l
--          JOIN ventas_tienda v ON v.id=l.venta_id
--          WHERE v.referencia_ticket='TICKET-003' AND l.numero_orden=2),
--         0.100,'Empleado ajeno','2026-11-01 12:00:00',
--         (SELECT id FROM empleados WHERE numero_interno='EMP-003'),0.00,FALSE);

-- ERROR ESPERADO: línea con importe que no coincide con cantidad por precio.
-- INSERT INTO lineas_venta_tienda
-- (venta_id,producto_id,numero_orden,cantidad,precio_unitario,importe)
-- VALUES ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-001'),
--         (SELECT id FROM productos WHERE referencia_comercial='ENV-AGUA-500'),
--         99,2,1.20,2.41);

-- ERROR ESPERADO: cambio de modalidad de un producto.
-- UPDATE productos
-- SET modalidad='GRANEL'
-- WHERE referencia_comercial='ENV-AGUA-500';

-- ERROR ESPERADO: reasignación de una tarjeta ya entregada.
-- UPDATE tarjetas_fidelizacion
-- SET cliente_id=(SELECT id FROM clientes WHERE codigo_cliente=1003)
-- WHERE numero_tarjeta='TAR-1001';

-- ERROR ESPERADO: responsable ajeno a la estación de la incidencia.
-- UPDATE incidencias
-- SET responsable_id=(SELECT id FROM empleados WHERE numero_interno='EMP-005')
-- WHERE referencia='INC-001';

-- ERROR ESPERADO: código de estación duplicado.
-- INSERT INTO estaciones
-- (codigo_estacion,nombre_comercial,direccion,telefono,fecha_apertura)
-- VALUES ('EST-001','Estación Duplicada','Calle Duplicada 1',NULL,'2026-01-01');

-- ERROR ESPERADO: número interno de empleado duplicado.
-- INSERT INTO empleados
-- (numero_interno,documento_identidad,nombre,fecha_incorporacion,estacion_id)
-- VALUES ('EMP-001','99999999Z','Empleado Duplicado','2026-01-01',
--         (SELECT id FROM estaciones WHERE codigo_estacion='EST-001'));

-- ERROR ESPERADO: referencia comercial de producto duplicada.
-- INSERT INTO productos
-- (referencia_comercial,descripcion,precio_venta_vigente,modalidad,estado)
-- VALUES ('ENV-AGUA-500','Producto Duplicado',2.00,'ENVASADO','ACTIVO');

-- ERROR ESPERADO: número de tarjeta duplicado.
-- INSERT INTO tarjetas_fidelizacion (numero_tarjeta,fecha_emision)
-- VALUES ('TAR-1001','2026-01-01');

-- ERROR ESPERADO: código de proveedor duplicado.
-- INSERT INTO proveedores
-- (codigo_proveedor,identificacion_fiscal,razon_social,telefono,email)
-- VALUES ('PROV-001','Z00000009','Proveedor Duplicado','930000009',NULL);

-- ERROR ESPERADO: código de campaña duplicado.
-- INSERT INTO campanias_promocionales
-- (codigo_campania,nombre,descripcion,fecha_inicio,fecha_fin)
-- VALUES ('CAM-001','Campaña Duplicada','Duplicada','2026-01-01','2026-12-31');

-- ERROR ESPERADO: referencia de incidencia duplicada.
-- INSERT INTO incidencias
-- (referencia,descripcion,fecha_hora_apertura,estacion_id,estado)
-- VALUES ('INC-001','Incidencia Duplicada','2026-11-01 12:00:00',
--         (SELECT id FROM estaciones WHERE codigo_estacion='EST-001'),'ABIERTA');

-- ERROR ESPERADO: línea con producto inexistente.
-- INSERT INTO lineas_venta_tienda
-- (venta_id,producto_id,numero_orden,cantidad,precio_unitario,importe)
-- VALUES ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-001'),
--         999999,99,1,1.00,1.00);

-- ERROR ESPERADO: venta con empleado inexistente.
-- INSERT INTO ventas_tienda
-- (referencia_ticket,estacion_id,empleado_id,cliente_id,fecha_hora)
-- VALUES ('TICKET-INEXISTENTE',
--         (SELECT id FROM estaciones WHERE codigo_estacion='EST-001'),
--         999999,NULL,'2026-11-01 12:00:00');

-- ERROR ESPERADO: tarjeta asignada a un cliente inexistente.
-- INSERT INTO tarjetas_fidelizacion
-- (numero_tarjeta,fecha_emision,cliente_id,fecha_asignacion)
-- VALUES ('TAR-INEXISTENTE','2026-01-01',999999,'2026-01-02');

-- ERROR ESPERADO: retirar el último surtidor de una estación.
-- START TRANSACTION;
-- SET @estacion_1 := (SELECT id FROM estaciones WHERE codigo_estacion='EST-001');
-- SET @surtidor_1 := (SELECT id FROM surtidores
--                     WHERE estacion_id=@estacion_1 ORDER BY id LIMIT 1);
-- SET @surtidor_2 := (SELECT id FROM surtidores
--                     WHERE estacion_id=@estacion_1 AND id<>@surtidor_1
--                     ORDER BY id LIMIT 1);
-- DELETE FROM surtidores WHERE id=@surtidor_2;
-- DELETE FROM surtidores WHERE id=@surtidor_1;
-- ROLLBACK;

-- ERROR ESPERADO: trasladar el único surtidor de una estación.
-- Ejecutar como bloque independiente; hacer ROLLBACK tras el error esperado.
-- START TRANSACTION;
-- INSERT INTO estaciones
--     (codigo_estacion,nombre_comercial,direccion,fecha_apertura)
-- VALUES ('EST-TEST-SUR','Estación de prueba','Dirección de prueba','2026-01-01');
-- SET @estacion_prueba_surtidor := LAST_INSERT_ID();
-- INSERT INTO surtidores
--     (estacion_id,codigo_equipo,numero_visible,combustible,estado)
-- VALUES (@estacion_prueba_surtidor,'SUR-TEST-UNICO','1','GASOLINA','OPERATIVO');
-- SET @surtidor_prueba := LAST_INSERT_ID();
-- UPDATE surtidores
-- SET estacion_id=(SELECT id FROM estaciones WHERE codigo_estacion='EST-001'),
--     numero_visible='99'
-- WHERE id=@surtidor_prueba;
-- ROLLBACK;

-- ERROR ESPERADO: trasladar el único acuerdo de un producto.
-- Ejecutar como bloque independiente; hacer ROLLBACK tras el error esperado.
-- START TRANSACTION;
-- INSERT INTO productos
--     (referencia_comercial,descripcion,precio_venta_vigente,modalidad,estado)
-- VALUES ('ENV-TEST-ACUERDO','Producto de prueba',1.00,'ENVASADO','ACTIVO');
-- SET @producto_prueba_acuerdo := LAST_INSERT_ID();
-- SET @proveedor_prueba_acuerdo :=
--     (SELECT id FROM proveedores WHERE codigo_proveedor='PROV-001');
-- INSERT INTO acuerdos_suministro
--     (proveedor_id,producto_id,referencia_proveedor,precio_compra,plazo_entrega_dias)
-- VALUES (@proveedor_prueba_acuerdo,@producto_prueba_acuerdo,'TEST-ACUERDO',0.50,2);
-- SET @acuerdo_prueba := LAST_INSERT_ID();
-- UPDATE acuerdos_suministro
-- SET producto_id=(SELECT id FROM productos WHERE referencia_comercial='GRAN-NUECES-1')
-- WHERE id=@acuerdo_prueba;
-- ROLLBACK;

-- ERROR ESPERADO: trasladar el único acuerdo de un proveedor.
-- Ejecutar como bloque independiente; hacer ROLLBACK tras el error esperado.
-- START TRANSACTION;
-- INSERT INTO proveedores
--     (codigo_proveedor,identificacion_fiscal,razon_social,telefono,email)
-- VALUES ('PROV-TEST-UPDATE','Z99999999','Proveedor de prueba','900000099',NULL);
-- SET @proveedor_prueba_update := LAST_INSERT_ID();
-- INSERT INTO acuerdos_suministro
--     (proveedor_id,producto_id,referencia_proveedor,precio_compra,plazo_entrega_dias)
-- VALUES (@proveedor_prueba_update,
--         (SELECT id FROM productos WHERE referencia_comercial='GRAN-NUECES-1'),
--         'TEST-PROVEEDOR',0.50,2);
-- SET @acuerdo_prueba_update := LAST_INSERT_ID();
-- UPDATE acuerdos_suministro
-- SET proveedor_id=(SELECT id FROM proveedores WHERE codigo_proveedor='PROV-001')
-- WHERE id=@acuerdo_prueba_update;
-- ROLLBACK;
