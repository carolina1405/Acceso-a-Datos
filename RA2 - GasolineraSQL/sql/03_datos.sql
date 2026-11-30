USE gasolinera;

START TRANSACTION;

INSERT INTO estaciones
    (codigo_estacion, nombre_comercial, direccion, telefono, fecha_apertura)
VALUES
    ('EST-001', 'Gasolinera Norte', 'Avenida Norte 100', '911000001', '2018-03-15'),
    ('EST-002', 'Gasolinera Sur', 'Avenida Sur 200', '911000002', '2019-06-20'),
    ('EST-003', 'Gasolinera Este', 'Avenida Este 300', '911000003', '2020-01-10'),
    ('EST-004', 'Gasolinera Oeste', 'Avenida Oeste 400', '911000004', '2021-09-05'),
    ('EST-005', 'Gasolinera Central', 'Plaza Central 500', '911000005', '2022-02-28');

INSERT INTO fichas
    (estacion_id, codigo_configuracion, serie_tickets, siguiente_numero, texto_pie)
VALUES
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-001'), 'CFG-001', 'NORTE-A', 1001, 'Gracias por su visita'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-002'), 'CFG-002', 'SUR-A', 2001, 'Gracias por su visita'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-003'), 'CFG-003', 'ESTE-A', 3001, 'Gracias por su visita'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-004'), 'CFG-004', 'OESTE-A', 4001, 'Gracias por su visita'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-005'), 'CFG-005', 'CENTRAL-A', 5001, 'Gracias por su visita');

INSERT INTO surtidores
    (estacion_id, codigo_equipo, numero_visible, combustible, estado)
VALUES
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-001'), 'SUR-001', '1', 'GASOLINA', 'OPERATIVO'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-001'), 'SUR-002', '2', 'DIÉSEL', 'OPERATIVO'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-002'), 'SUR-003', '1', 'GASOLINA', 'AVERIADO'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-002'), 'SUR-004', '2', 'DIÉSEL', 'EN_MANTENIMIENTO'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-003'), 'SUR-005', '1', 'GASES_Y_ALTERNATIVOS', 'OPERATIVO'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-003'), 'SUR-006', '2', 'GASOLINA', 'OPERATIVO'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-004'), 'SUR-007', '1', 'DIÉSEL', 'OPERATIVO'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-004'), 'SUR-008', '2', 'GASOLINA', 'OPERATIVO'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-005'), 'SUR-009', '1', 'GASOLINA', 'OPERATIVO'),
    ((SELECT id FROM estaciones WHERE codigo_estacion='EST-005'), 'SUR-010', '2', 'DIÉSEL', 'OPERATIVO');

INSERT INTO clientes
    (codigo_cliente, nombre, telefono, email, matricula)
VALUES
    (1001, 'Ana López', '600123456', 'ana@example.com', '1234ABC'),
    (1002, 'Óscar Pérez', '600123457', NULL, '2345BCD'),
    (1003, 'Lucía Martín', NULL, 'lucia@example.com', NULL),
    (1004, 'Daniel Ruiz', '600123459', NULL, '4567DEF'),
    (1005, 'María Soto', '600123460', 'maria@example.com', NULL);

INSERT INTO tarjetas_fidelizacion
    (numero_tarjeta, fecha_emision, cliente_id, fecha_asignacion)
VALUES
    ('TAR-1001', '2024-01-10', (SELECT id FROM clientes WHERE codigo_cliente=1001), '2024-01-15'),
    ('TAR-1002', '2024-02-10', (SELECT id FROM clientes WHERE codigo_cliente=1002), '2024-02-11'),
    ('TAR-1003', '2024-03-10', NULL, NULL),
    ('TAR-1004', '2024-04-10', NULL, NULL),
    ('TAR-1005', '2024-05-10', (SELECT id FROM clientes WHERE codigo_cliente=1005), '2024-05-12');

-- Primero se insertan los empleados sin supervisor para evitar que MariaDB
-- lea la tabla destino desde un subquery del mismo INSERT.
INSERT INTO empleados
    (numero_interno, documento_identidad, nombre, telefono, email, fecha_incorporacion, estacion_id, supervisor_id)
VALUES
    ('EMP-001', '12345678A', 'Carmen Jefa', '610000001', 'carmen@example.com', '2018-03-15',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-001'), NULL),
    ('EMP-002', '12345678B', 'Pablo Supervisor', '610000002', NULL, '2019-01-15',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-001'), NULL),
    ('EMP-003', '12345678C', 'Laura Cajera', NULL, 'laura@example.com', '2020-04-10',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-001'), NULL),
    ('EMP-004', '12345678D', 'Miguel Tienda', '610000004', NULL, '2021-05-10',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-002'), NULL),
    ('EMP-005', '12345678E', 'Sara Nuevas', NULL, 'sara@example.com', '2024-03-01',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-003'), NULL),
    ('EMP-006', '12345678F', 'Nuria Sin Funciones', '610000006', NULL, '2025-02-01',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-004'), NULL);

-- Los supervisores se asignan con self-joins, válidos en MariaDB.
UPDATE empleados AS subordinado
JOIN empleados AS supervisor ON supervisor.numero_interno='EMP-001'
SET subordinado.supervisor_id=supervisor.id
WHERE subordinado.numero_interno='EMP-002';

UPDATE empleados AS subordinado
JOIN empleados AS supervisor ON supervisor.numero_interno='EMP-002'
SET subordinado.supervisor_id=supervisor.id
WHERE subordinado.numero_interno='EMP-003';

UPDATE empleados AS subordinado
JOIN empleados AS supervisor ON supervisor.numero_interno='EMP-001'
SET subordinado.supervisor_id=supervisor.id
WHERE subordinado.numero_interno='EMP-004';

UPDATE empleados AS subordinado
JOIN empleados AS supervisor ON supervisor.numero_interno='EMP-004'
SET subordinado.supervisor_id=supervisor.id
WHERE subordinado.numero_interno='EMP-005';

UPDATE empleados AS subordinado
JOIN empleados AS supervisor ON supervisor.numero_interno='EMP-004'
SET subordinado.supervisor_id=supervisor.id
WHERE subordinado.numero_interno='EMP-006';

INSERT INTO asignaciones_funciones (empleado_id, tipo, fecha_inicio, fecha_fin)
VALUES
    ((SELECT id FROM empleados WHERE numero_interno='EMP-001'), 'JEFE_ESTACION', '2018-03-15', NULL),
    ((SELECT id FROM empleados WHERE numero_interno='EMP-001'), 'CAJERO', '2024-01-01', NULL),
    ((SELECT id FROM empleados WHERE numero_interno='EMP-002'), 'RESPONSABLE_TIENDA', '2020-01-01', '2024-12-31'),
    ((SELECT id FROM empleados WHERE numero_interno='EMP-003'), 'CAJERO', '2020-04-10', NULL),
    ((SELECT id FROM empleados WHERE numero_interno='EMP-003'), 'EXPENDEDOR', '2022-01-01', NULL),
    ((SELECT id FROM empleados WHERE numero_interno='EMP-004'), 'RESPONSABLE_TIENDA', '2024-01-01', NULL),
    ((SELECT id FROM empleados WHERE numero_interno='EMP-004'), 'JEFE_ESTACION', '2025-01-01', NULL),
    ((SELECT id FROM empleados WHERE numero_interno='EMP-005'), 'EXPENDEDOR', '2024-03-01', '2024-12-31'),
    ((SELECT id FROM empleados WHERE numero_interno='EMP-005'), 'EXPENDEDOR', '2025-01-01', NULL);

INSERT INTO asignaciones_cajero (asignacion_id, limite_devoluciones)
SELECT id, 100.00 FROM asignaciones_funciones af
WHERE af.tipo='CAJERO' AND af.empleado_id=(SELECT id FROM empleados WHERE numero_interno='EMP-001')
LIMIT 1;
INSERT INTO asignaciones_cajero (asignacion_id, limite_devoluciones)
SELECT id, 50.00 FROM asignaciones_funciones af
WHERE af.tipo='CAJERO' AND af.empleado_id=(SELECT id FROM empleados WHERE numero_interno='EMP-003')
LIMIT 1;

INSERT INTO asignaciones_expendedor (asignacion_id, numero_acreditacion, fecha_caducidad)
SELECT id, 'ACR-EX-003', '2027-12-31' FROM asignaciones_funciones
WHERE tipo='EXPENDEDOR' AND empleado_id=(SELECT id FROM empleados WHERE numero_interno='EMP-003') LIMIT 1;
INSERT INTO asignaciones_expendedor (asignacion_id, numero_acreditacion, fecha_caducidad)
SELECT id, 'ACR-EX-005', '2028-12-31' FROM asignaciones_funciones
WHERE tipo='EXPENDEDOR' AND empleado_id=(SELECT id FROM empleados WHERE numero_interno='EMP-005') AND fecha_fin IS NULL LIMIT 1;
INSERT INTO asignaciones_expendedor (asignacion_id, numero_acreditacion, fecha_caducidad)
SELECT id, 'ACR-EX-005-ANT', '2024-12-31' FROM asignaciones_funciones
WHERE tipo='EXPENDEDOR' AND empleado_id=(SELECT id FROM empleados WHERE numero_interno='EMP-005') AND fecha_fin IS NOT NULL LIMIT 1;

INSERT INTO asignaciones_responsable_tienda (asignacion_id, presupuesto_compras)
SELECT id, 5000.00 FROM asignaciones_funciones
WHERE tipo='RESPONSABLE_TIENDA' AND empleado_id=(SELECT id FROM empleados WHERE numero_interno='EMP-004') LIMIT 1;
INSERT INTO asignaciones_responsable_tienda (asignacion_id, presupuesto_compras)
SELECT id, 3500.00 FROM asignaciones_funciones
WHERE tipo='RESPONSABLE_TIENDA' AND empleado_id=(SELECT id FROM empleados WHERE numero_interno='EMP-002') LIMIT 1;

INSERT INTO asignaciones_jefe_estacion (asignacion_id, nivel_autorizacion)
SELECT id, 3 FROM asignaciones_funciones
WHERE tipo='JEFE_ESTACION' AND empleado_id=(SELECT id FROM empleados WHERE numero_interno='EMP-001') LIMIT 1;
INSERT INTO asignaciones_jefe_estacion (asignacion_id, nivel_autorizacion)
SELECT id, 2 FROM asignaciones_funciones
WHERE tipo='JEFE_ESTACION' AND empleado_id=(SELECT id FROM empleados WHERE numero_interno='EMP-004') LIMIT 1;

INSERT INTO proveedores
    (codigo_proveedor, identificacion_fiscal, razon_social, telefono, email)
VALUES
    ('PROV-001', 'A00000001', 'Distribuciones Centro SA', '920000001', 'centro@example.com'),
    ('PROV-002', 'B00000002', 'Suministros Sur SL', '920000002', NULL),
    ('PROV-003', 'C00000003', 'Alimentos Norte SA', NULL, 'norte@example.com'),
    ('PROV-004', 'D00000004', 'Envases Ibéricos SL', '920000004', NULL),
    ('PROV-005', 'E00000005', 'Comercial Mayorista SA', '920000005', 'mayorista@example.com');

INSERT INTO productos
    (referencia_comercial, descripcion, precio_venta_vigente, modalidad, estado)
VALUES
    ('ENV-AGUA-500', 'Agua mineral 500 ml', 1.20, 'ENVASADO', 'ACTIVO'),
    ('ENV-CAF-200', 'Café preparado 200 ml', 1.80, 'ENVASADO', 'ACTIVO'),
    ('ENV-SNACK-100', 'Snack salado 100 g', 2.10, 'ENVASADO', 'ACTIVO'),
    ('GRAN-NUECES-1', 'Nueces a granel', 12.50, 'GRANEL', 'ACTIVO'),
    ('GRAN-FRUTOS-1', 'Frutos secos a granel', 14.00, 'GRANEL', 'RETIRADO');

INSERT INTO productos_envasados (producto_id, formato_envase)
SELECT id, 'Botella 500 ml' FROM productos WHERE referencia_comercial='ENV-AGUA-500';
INSERT INTO productos_envasados (producto_id, formato_envase)
SELECT id, 'Taza 200 ml' FROM productos WHERE referencia_comercial='ENV-CAF-200';
INSERT INTO productos_envasados (producto_id, formato_envase)
SELECT id, 'Bolsa 100 g' FROM productos WHERE referencia_comercial='ENV-SNACK-100';

INSERT INTO productos_granel (producto_id, precision_pesada)
SELECT id, 3 FROM productos WHERE referencia_comercial='GRAN-NUECES-1';
INSERT INTO productos_granel (producto_id, precision_pesada)
SELECT id, 2 FROM productos WHERE referencia_comercial='GRAN-FRUTOS-1';

INSERT INTO historial_precios
    (producto_id, precio_anterior, precio_nuevo, fecha_hora)
VALUES
    ((SELECT id FROM productos WHERE referencia_comercial='GRAN-NUECES-1'),
     11.90, 12.50, '2026-01-15 10:00:00');

INSERT INTO acuerdos_suministro
    (proveedor_id, producto_id, referencia_proveedor, precio_compra, plazo_entrega_dias)
VALUES
    ((SELECT id FROM proveedores WHERE codigo_proveedor='PROV-001'), (SELECT id FROM productos WHERE referencia_comercial='ENV-AGUA-500'), 'AGUA-500-P1', 0.75, 2),
    ((SELECT id FROM proveedores WHERE codigo_proveedor='PROV-004'), (SELECT id FROM productos WHERE referencia_comercial='ENV-AGUA-500'), 'AGUA-500-P4', 0.70, 5),
    ((SELECT id FROM proveedores WHERE codigo_proveedor='PROV-001'), (SELECT id FROM productos WHERE referencia_comercial='ENV-CAF-200'), 'CAFE-200-P1', 1.10, 2),
    ((SELECT id FROM proveedores WHERE codigo_proveedor='PROV-005'), (SELECT id FROM productos WHERE referencia_comercial='ENV-SNACK-100'), 'SNACK-100-P5', 1.30, 3),
    ((SELECT id FROM proveedores WHERE codigo_proveedor='PROV-003'), (SELECT id FROM productos WHERE referencia_comercial='GRAN-NUECES-1'), 'NUECES-P3', 8.50, 4),
    ((SELECT id FROM proveedores WHERE codigo_proveedor='PROV-002'), (SELECT id FROM productos WHERE referencia_comercial='GRAN-NUECES-1'), 'NUECES-P2', 8.20, 6),
    ((SELECT id FROM proveedores WHERE codigo_proveedor='PROV-003'), (SELECT id FROM productos WHERE referencia_comercial='GRAN-FRUTOS-1'), 'FRUTOS-P3', 9.50, 4);

INSERT INTO campanias_promocionales
    (codigo_campania, nombre, descripcion, fecha_inicio, fecha_fin)
VALUES
    ('CAM-001', 'Verano', 'Campaña de verano', '2026-06-01', '2026-08-31'),
    ('CAM-002', 'Navidad', 'Campaña de Navidad', '2026-12-01', '2026-12-31'),
    ('CAM-003', 'Combustible', 'Ahorro en repostajes', '2026-01-01', '2026-12-31'),
    ('CAM-004', 'Tienda', 'Promoción de tienda', '2026-03-01', '2026-09-30'),
    ('CAM-005', 'Nuevos Clientes', 'Bienvenida', '2026-01-01', '2026-12-31');

INSERT INTO inscripciones_campania (campania_id, cliente_id, fecha_inscripcion)
VALUES
    ((SELECT id FROM campanias_promocionales WHERE codigo_campania='CAM-001'), (SELECT id FROM clientes WHERE codigo_cliente=1001), '2026-06-05'),
    ((SELECT id FROM campanias_promocionales WHERE codigo_campania='CAM-001'), (SELECT id FROM clientes WHERE codigo_cliente=1002), '2026-06-10'),
    ((SELECT id FROM campanias_promocionales WHERE codigo_campania='CAM-003'), (SELECT id FROM clientes WHERE codigo_cliente=1001), '2026-02-01'),
    ((SELECT id FROM campanias_promocionales WHERE codigo_campania='CAM-004'), (SELECT id FROM clientes WHERE codigo_cliente=1003), '2026-04-01'),
    ((SELECT id FROM campanias_promocionales WHERE codigo_campania='CAM-005'), (SELECT id FROM clientes WHERE codigo_cliente=1005), '2026-01-20');

INSERT INTO pagos_repostaje
    (codigo_pago, cliente_id, fecha, importe, litros, combustible)
VALUES
    (1, (SELECT id FROM clientes WHERE codigo_cliente=1001), '2026-10-01', 45.20, 38.500, 'GASOLINA'),
    (2, (SELECT id FROM clientes WHERE codigo_cliente=1001), '2026-10-02', 30.00, 25.000, 'DIÉSEL'),
    (3, (SELECT id FROM clientes WHERE codigo_cliente=1002), '2026-10-03', 52.75, 45.100, 'GASOLINA'),
    (4, (SELECT id FROM clientes WHERE codigo_cliente=1004), '2026-10-04', 40.00, 34.200, 'DIÉSEL'),
    (5, (SELECT id FROM clientes WHERE codigo_cliente=1005), '2026-10-05', 60.00, 51.300, 'GASES_Y_ALTERNATIVOS');

INSERT INTO ventas_tienda
    (referencia_ticket, estacion_id, empleado_id, cliente_id, fecha_hora, estado_cobro)
VALUES
    ('TICKET-001', (SELECT id FROM estaciones WHERE codigo_estacion='EST-001'),
        (SELECT id FROM empleados WHERE numero_interno='EMP-003'),
        (SELECT id FROM clientes WHERE codigo_cliente=1001), '2026-10-10 10:00:00', 'PENDIENTE'),
    ('TICKET-002', (SELECT id FROM estaciones WHERE codigo_estacion='EST-001'),
        (SELECT id FROM empleados WHERE numero_interno='EMP-003'), NULL, '2026-10-10 11:00:00', 'PENDIENTE'),
    ('TICKET-003', (SELECT id FROM estaciones WHERE codigo_estacion='EST-002'),
        (SELECT id FROM empleados WHERE numero_interno='EMP-004'),
        (SELECT id FROM clientes WHERE codigo_cliente=1002), '2026-10-11 12:00:00', 'PENDIENTE'),
    ('TICKET-004', (SELECT id FROM estaciones WHERE codigo_estacion='EST-003'),
        (SELECT id FROM empleados WHERE numero_interno='EMP-005'),
        (SELECT id FROM clientes WHERE codigo_cliente=1003), '2026-10-12 09:00:00', 'PENDIENTE'),
    ('TICKET-005', (SELECT id FROM estaciones WHERE codigo_estacion='EST-001'),
        (SELECT id FROM empleados WHERE numero_interno='EMP-001'), NULL, '2026-10-12 16:00:00', 'PENDIENTE');

INSERT INTO lineas_venta_tienda
    (venta_id, producto_id, numero_orden, cantidad, precio_unitario, importe)
VALUES
    ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-001'), (SELECT id FROM productos WHERE referencia_comercial='ENV-AGUA-500'), 1, 2, 1.20, 2.40),
    ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-001'), (SELECT id FROM productos WHERE referencia_comercial='GRAN-NUECES-1'), 2, 0.500, 12.50, 6.25),
    ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-002'), (SELECT id FROM productos WHERE referencia_comercial='ENV-CAF-200'), 1, 1, 1.80, 1.80),
    ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-002'), (SELECT id FROM productos WHERE referencia_comercial='ENV-SNACK-100'), 2, 3, 2.10, 6.30),
    ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-003'), (SELECT id FROM productos WHERE referencia_comercial='ENV-AGUA-500'), 1, 4, 1.20, 4.80),
    ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-003'), (SELECT id FROM productos WHERE referencia_comercial='GRAN-NUECES-1'), 2, 0.750, 12.50, 9.38),
    ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-004'), (SELECT id FROM productos WHERE referencia_comercial='ENV-CAF-200'), 1, 2, 1.80, 3.60),
    ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-004'), (SELECT id FROM productos WHERE referencia_comercial='GRAN-FRUTOS-1'), 2, 0.25, 14.00, 3.50),
    ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-005'), (SELECT id FROM productos WHERE referencia_comercial='ENV-SNACK-100'), 1, 2, 2.10, 4.20),
    ((SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-005'), (SELECT id FROM productos WHERE referencia_comercial='ENV-AGUA-500'), 2, 3, 1.20, 3.60);

-- Guardar antes los ID evita que MariaDB considere ventas_tienda una tabla
-- fuente de este INSERT mientras sus triggers recalculan estado_cobro.
SET @venta_ticket_001 := (SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-001');
SET @venta_ticket_002 := (SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-002');
SET @venta_ticket_003 := (SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-003');
SET @venta_ticket_004 := (SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-004');
SET @venta_ticket_005 := (SELECT id FROM ventas_tienda WHERE referencia_ticket='TICKET-005');

INSERT INTO cobros_tienda (venta_id, importe, fecha_hora, medio_pago)
VALUES
    (@venta_ticket_001, 4.00, '2026-10-10 10:05:00', 'EFECTIVO'),
    (@venta_ticket_001, 4.65, '2026-10-10 10:06:00', 'TARJETA'),
    (@venta_ticket_002, 8.10, '2026-10-10 11:10:00', 'EFECTIVO'),
    (@venta_ticket_003, 7.00, '2026-10-11 12:10:00', 'TARJETA'),
    (@venta_ticket_003, 7.18, '2026-10-11 12:12:00', 'EFECTIVO'),
    (@venta_ticket_004, 7.10, '2026-10-12 09:10:00', 'TRANSFERENCIA'),
    (@venta_ticket_005, 3.80, '2026-10-12 16:10:00', 'EFECTIVO'),
    (@venta_ticket_005, 4.00, '2026-10-12 16:12:00', 'OTRO');

INSERT INTO devoluciones
    (linea_venta_id, cantidad, motivo, fecha_hora, empleado_id, importe_reintegrado, apta_para_reventa)
VALUES
    ((SELECT l.id FROM lineas_venta_tienda l JOIN ventas_tienda v ON v.id=l.venta_id
      WHERE v.referencia_ticket='TICKET-001' AND l.numero_orden=1), 1, 'Envase defectuoso', '2026-10-11 10:00:00',
      (SELECT id FROM empleados WHERE numero_interno='EMP-003'), 1.20, TRUE),
    ((SELECT l.id FROM lineas_venta_tienda l JOIN ventas_tienda v ON v.id=l.venta_id
      WHERE v.referencia_ticket='TICKET-001' AND l.numero_orden=1), 1, 'Segunda unidad defectuosa', '2026-10-12 10:00:00',
      (SELECT id FROM empleados WHERE numero_interno='EMP-003'), 1.20, TRUE),
    ((SELECT l.id FROM lineas_venta_tienda l JOIN ventas_tienda v ON v.id=l.venta_id
      WHERE v.referencia_ticket='TICKET-002' AND l.numero_orden=1), 1, 'Producto en mal estado', '2026-10-13 11:00:00',
      (SELECT id FROM empleados WHERE numero_interno='EMP-003'), 1.80, FALSE),
    ((SELECT l.id FROM lineas_venta_tienda l JOIN ventas_tienda v ON v.id=l.venta_id
      WHERE v.referencia_ticket='TICKET-003' AND l.numero_orden=2), 0.250, 'Devolución parcial de granel', '2026-10-14 12:00:00',
      (SELECT id FROM empleados WHERE numero_interno='EMP-004'), 3.13, FALSE),
    ((SELECT l.id FROM lineas_venta_tienda l JOIN ventas_tienda v ON v.id=l.venta_id
      WHERE v.referencia_ticket='TICKET-003' AND l.numero_orden=2), 0.250, 'Segunda devolución parcial de granel', '2026-10-15 12:00:00',
      (SELECT id FROM empleados WHERE numero_interno='EMP-004'), 3.13, FALSE),
    ((SELECT l.id FROM lineas_venta_tienda l JOIN ventas_tienda v ON v.id=l.venta_id
      WHERE v.referencia_ticket='TICKET-004' AND l.numero_orden=1), 1, 'Café derramado', '2026-10-15 09:30:00',
      (SELECT id FROM empleados WHERE numero_interno='EMP-005'), 1.80, FALSE);

INSERT INTO incidencias
    (referencia, descripcion, fecha_hora_apertura, estacion_id, responsable_id, estado)
VALUES
    ('INC-001', 'Revisión de surtidor', '2026-10-10 08:00:00',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-001'),
        (SELECT id FROM empleados WHERE numero_interno='EMP-002'), 'EN_CURSO'),
    ('INC-002', 'Limpieza dispensador', '2026-10-10 09:00:00',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-002'), NULL, 'ABIERTA'),
    ('INC-003', 'Fallo de impresora', '2026-10-11 09:30:00',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-002'),
        (SELECT id FROM empleados WHERE numero_interno='EMP-004'), 'EN_CURSO'),
    ('INC-004', 'Comprobación segura', '2026-10-12 09:30:00',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-003'),
        (SELECT id FROM empleados WHERE numero_interno='EMP-005'), 'ABIERTA'),
    ('INC-005', 'Mantenimiento eléctrico', '2026-10-13 10:00:00',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-005'), NULL, 'ABIERTA'),
    ('INC-006', 'Reposición de tienda', '2026-10-14 10:00:00',
        (SELECT id FROM estaciones WHERE codigo_estacion='EST-002'),
        (SELECT id FROM empleados WHERE numero_interno='EMP-004'), 'EN_CURSO');

COMMIT;
