CREATE DATABASE IF NOT EXISTS gasolinera
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE gasolinera;

CREATE TABLE IF NOT EXISTS estaciones (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    codigo_estacion VARCHAR(30) NOT NULL,
    nombre_comercial VARCHAR(100) NOT NULL,
    direccion VARCHAR(255) NOT NULL,
    telefono VARCHAR(30) NULL,
    fecha_apertura DATE NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_estaciones_codigo (codigo_estacion)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS fichas (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    estacion_id BIGINT UNSIGNED NOT NULL,
    codigo_configuracion VARCHAR(30) NOT NULL,
    serie_tickets VARCHAR(20) NOT NULL,
    siguiente_numero INT UNSIGNED NOT NULL,
    texto_pie VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_fichas_estacion (estacion_id),
    UNIQUE KEY uq_fichas_codigo (codigo_configuracion),
    CONSTRAINT fk_fichas_estacion FOREIGN KEY (estacion_id)
        REFERENCES estaciones(id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS surtidores (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    estacion_id BIGINT UNSIGNED NOT NULL,
    codigo_equipo VARCHAR(30) NOT NULL,
    numero_visible VARCHAR(20) NOT NULL,
    combustible ENUM('GASOLINA', 'DIÉSEL', 'GASES_Y_ALTERNATIVOS') NOT NULL,
    estado ENUM('OPERATIVO', 'AVERIADO', 'EN_MANTENIMIENTO') NOT NULL DEFAULT 'OPERATIVO',
    PRIMARY KEY (id),
    UNIQUE KEY uq_surtidores_codigo (codigo_equipo),
    UNIQUE KEY uq_surtidor_numero_en_estacion (estacion_id, numero_visible),
    CONSTRAINT fk_surtidores_estacion FOREIGN KEY (estacion_id)
        REFERENCES estaciones(id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS clientes (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    codigo_cliente INT UNSIGNED NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    telefono VARCHAR(30) NULL,
    email VARCHAR(150) NULL,
    matricula VARCHAR(20) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_clientes_codigo (codigo_cliente),
    CONSTRAINT chk_clientes_contacto CHECK (
        (telefono IS NOT NULL AND TRIM(telefono) <> '')
        OR (email IS NOT NULL AND TRIM(email) <> '')
    )
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS tarjetas_fidelizacion (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    numero_tarjeta VARCHAR(50) NOT NULL,
    fecha_emision DATE NOT NULL,
    cliente_id BIGINT UNSIGNED NULL,
    fecha_asignacion DATE NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_tarjetas_numero (numero_tarjeta),
    UNIQUE KEY uq_tarjetas_cliente (cliente_id),
    CONSTRAINT fk_tarjetas_cliente FOREIGN KEY (cliente_id)
        REFERENCES clientes(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT chk_tarjetas_asignacion CHECK (
        (cliente_id IS NULL AND fecha_asignacion IS NULL)
        OR (cliente_id IS NOT NULL AND fecha_asignacion IS NOT NULL
            AND fecha_asignacion >= fecha_emision)
    )
) ENGINE=InnoDB;

-- Actualiza instalaciones anteriores solo si la FK todavía permite SET NULL.
SET @tarjetas_fk_borrar := IF(
    EXISTS (
        SELECT 1
        FROM information_schema.REFERENTIAL_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'tarjetas_fidelizacion'
          AND CONSTRAINT_NAME = 'fk_tarjetas_cliente'
          AND DELETE_RULE <> 'RESTRICT'
    ),
    'ALTER TABLE tarjetas_fidelizacion DROP FOREIGN KEY fk_tarjetas_cliente',
    'SELECT 1'
);
PREPARE stmt_tarjetas_fk_borrar FROM @tarjetas_fk_borrar;
EXECUTE stmt_tarjetas_fk_borrar;
DEALLOCATE PREPARE stmt_tarjetas_fk_borrar;

SET @tarjetas_fk_crear := IF(
    NOT EXISTS (
        SELECT 1
        FROM information_schema.REFERENTIAL_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'tarjetas_fidelizacion'
          AND CONSTRAINT_NAME = 'fk_tarjetas_cliente'
    ),
    'ALTER TABLE tarjetas_fidelizacion ADD CONSTRAINT fk_tarjetas_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id) ON UPDATE RESTRICT ON DELETE RESTRICT',
    'SELECT 1'
);
PREPARE stmt_tarjetas_fk_crear FROM @tarjetas_fk_crear;
EXECUTE stmt_tarjetas_fk_crear;
DEALLOCATE PREPARE stmt_tarjetas_fk_crear;

CREATE TABLE IF NOT EXISTS empleados (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    numero_interno VARCHAR(30) NOT NULL,
    documento_identidad VARCHAR(30) NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    telefono VARCHAR(30) NULL,
    email VARCHAR(150) NULL,
    fecha_incorporacion DATE NOT NULL,
    estacion_id BIGINT UNSIGNED NOT NULL,
    supervisor_id BIGINT UNSIGNED NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_empleados_numero (numero_interno),
    UNIQUE KEY uq_empleados_documento (documento_identidad),
    CONSTRAINT fk_empleados_estacion FOREIGN KEY (estacion_id)
        REFERENCES estaciones(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_empleados_supervisor FOREIGN KEY (supervisor_id)
        REFERENCES empleados(id) ON UPDATE RESTRICT ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS asignaciones_funciones (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    empleado_id BIGINT UNSIGNED NOT NULL,
    tipo ENUM('CAJERO', 'EXPENDEDOR', 'RESPONSABLE_TIENDA', 'JEFE_ESTACION') NOT NULL,
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE NULL,
    PRIMARY KEY (id),
    KEY idx_asignaciones_periodo (empleado_id, tipo, fecha_inicio, fecha_fin),
    CONSTRAINT fk_asignaciones_empleado FOREIGN KEY (empleado_id)
        REFERENCES empleados(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT chk_asignaciones_fecha CHECK (fecha_fin IS NULL OR fecha_fin >= fecha_inicio)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS asignaciones_cajero (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    asignacion_id BIGINT UNSIGNED NOT NULL,
    limite_devoluciones DECIMAL(12,2) UNSIGNED NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_asignaciones_cajero (asignacion_id),
    CONSTRAINT fk_asignaciones_cajero FOREIGN KEY (asignacion_id)
        REFERENCES asignaciones_funciones(id) ON UPDATE RESTRICT ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS asignaciones_expendedor (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    asignacion_id BIGINT UNSIGNED NOT NULL,
    numero_acreditacion VARCHAR(50) NOT NULL,
    fecha_caducidad DATE NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_asignaciones_expendedor (asignacion_id),
    CONSTRAINT fk_asignaciones_expendedor FOREIGN KEY (asignacion_id)
        REFERENCES asignaciones_funciones(id) ON UPDATE RESTRICT ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS asignaciones_responsable_tienda (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    asignacion_id BIGINT UNSIGNED NOT NULL,
    presupuesto_compras DECIMAL(12,2) UNSIGNED NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_asignaciones_responsable (asignacion_id),
    CONSTRAINT fk_asignaciones_responsable FOREIGN KEY (asignacion_id)
        REFERENCES asignaciones_funciones(id) ON UPDATE RESTRICT ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS asignaciones_jefe_estacion (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    asignacion_id BIGINT UNSIGNED NOT NULL,
    nivel_autorizacion TINYINT UNSIGNED NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_asignaciones_jefe (asignacion_id),
    CONSTRAINT fk_asignaciones_jefe FOREIGN KEY (asignacion_id)
        REFERENCES asignaciones_funciones(id) ON UPDATE RESTRICT ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS proveedores (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    codigo_proveedor VARCHAR(30) NOT NULL,
    identificacion_fiscal VARCHAR(30) NOT NULL,
    razon_social VARCHAR(150) NOT NULL,
    telefono VARCHAR(30) NULL,
    email VARCHAR(150) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_proveedores_codigo (codigo_proveedor),
    UNIQUE KEY uq_proveedores_fiscal (identificacion_fiscal),
    CONSTRAINT chk_proveedores_contacto CHECK (
        (telefono IS NOT NULL AND TRIM(telefono) <> '')
        OR (email IS NOT NULL AND TRIM(email) <> '')
    )
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS productos (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    referencia_comercial VARCHAR(50) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    precio_venta_vigente DECIMAL(12,2) UNSIGNED NOT NULL,
    modalidad ENUM('ENVASADO', 'GRANEL') NOT NULL,
    estado ENUM('ACTIVO', 'RETIRADO') NOT NULL DEFAULT 'ACTIVO',
    PRIMARY KEY (id),
    UNIQUE KEY uq_productos_referencia (referencia_comercial),
    CONSTRAINT chk_productos_precio CHECK (precio_venta_vigente > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS productos_envasados (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    producto_id BIGINT UNSIGNED NOT NULL,
    formato_envase VARCHAR(50) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_productos_envasados_producto (producto_id),
    CONSTRAINT fk_envasados_producto FOREIGN KEY (producto_id)
        REFERENCES productos(id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS productos_granel (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    producto_id BIGINT UNSIGNED NOT NULL,
    precision_pesada TINYINT UNSIGNED NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_productos_granel_producto (producto_id),
    CONSTRAINT fk_granel_producto FOREIGN KEY (producto_id)
        REFERENCES productos(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT chk_precision_pesada CHECK (precision_pesada BETWEEN 0 AND 6)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS acuerdos_suministro (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    proveedor_id BIGINT UNSIGNED NOT NULL,
    producto_id BIGINT UNSIGNED NOT NULL,
    referencia_proveedor VARCHAR(50) NOT NULL,
    precio_compra DECIMAL(12,2) UNSIGNED NOT NULL,
    plazo_entrega_dias TINYINT UNSIGNED NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_acuerdo_proveedor_producto (proveedor_id, producto_id),
    CONSTRAINT fk_acuerdos_proveedor FOREIGN KEY (proveedor_id)
        REFERENCES proveedores(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_acuerdos_producto FOREIGN KEY (producto_id)
        REFERENCES productos(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT chk_acuerdos_precio CHECK (precio_compra > 0),
    CONSTRAINT chk_acuerdos_plazo CHECK (plazo_entrega_dias > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS pagos_repostaje (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    codigo_pago INT UNSIGNED NOT NULL,
    cliente_id BIGINT UNSIGNED NOT NULL,
    fecha DATE NOT NULL,
    importe DECIMAL(12,2) UNSIGNED NOT NULL,
    litros DECIMAL(12,3) UNSIGNED NOT NULL,
    combustible ENUM('GASOLINA', 'DIÉSEL', 'GASES_Y_ALTERNATIVOS') NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_pagos_repostaje_codigo (codigo_pago),
    CONSTRAINT fk_pagos_repostaje_cliente FOREIGN KEY (cliente_id)
        REFERENCES clientes(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT chk_pagos_repostaje_importe CHECK (importe > 0),
    CONSTRAINT chk_pagos_repostaje_litros CHECK (litros > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS campanias_promocionales (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    codigo_campania VARCHAR(30) NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_campanias_codigo (codigo_campania),
    CONSTRAINT chk_campanias_fecha CHECK (fecha_fin >= fecha_inicio)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS inscripciones_campania (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    campania_id BIGINT UNSIGNED NOT NULL,
    cliente_id BIGINT UNSIGNED NOT NULL,
    fecha_inscripcion DATE NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_inscripcion_cliente_campania (campania_id, cliente_id),
    CONSTRAINT fk_inscripciones_campania FOREIGN KEY (campania_id)
        REFERENCES campanias_promocionales(id) ON UPDATE RESTRICT ON DELETE CASCADE,
    CONSTRAINT fk_inscripciones_cliente FOREIGN KEY (cliente_id)
        REFERENCES clientes(id) ON UPDATE RESTRICT ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ventas_tienda (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    referencia_ticket VARCHAR(50) NOT NULL,
    estacion_id BIGINT UNSIGNED NOT NULL,
    empleado_id BIGINT UNSIGNED NOT NULL,
    cliente_id BIGINT UNSIGNED NULL,
    fecha_hora DATETIME NOT NULL,
    estado_cobro ENUM('PENDIENTE', 'PARCIAL', 'PAGADA') NOT NULL DEFAULT 'PENDIENTE',
    PRIMARY KEY (id),
    UNIQUE KEY uq_ventas_referencia (referencia_ticket),
    CONSTRAINT fk_ventas_estacion FOREIGN KEY (estacion_id)
        REFERENCES estaciones(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_ventas_empleado FOREIGN KEY (empleado_id)
        REFERENCES empleados(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_ventas_cliente FOREIGN KEY (cliente_id)
        REFERENCES clientes(id) ON UPDATE RESTRICT ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS lineas_venta_tienda (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    venta_id BIGINT UNSIGNED NOT NULL,
    producto_id BIGINT UNSIGNED NOT NULL,
    numero_orden INT UNSIGNED NOT NULL,
    cantidad DECIMAL(15,6) UNSIGNED NOT NULL,
    precio_unitario DECIMAL(12,2) UNSIGNED NOT NULL,
    importe DECIMAL(12,2) UNSIGNED NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_linea_venta_orden (venta_id, numero_orden),
    CONSTRAINT fk_lineas_venta FOREIGN KEY (venta_id)
        REFERENCES ventas_tienda(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_lineas_producto FOREIGN KEY (producto_id)
        REFERENCES productos(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT chk_lineas_cantidad CHECK (cantidad > 0),
    CONSTRAINT chk_lineas_precio CHECK (precio_unitario > 0),
    CONSTRAINT chk_lineas_importe CHECK (importe > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cobros_tienda (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    venta_id BIGINT UNSIGNED NOT NULL,
    importe DECIMAL(12,2) UNSIGNED NOT NULL,
    fecha_hora DATETIME NOT NULL,
    medio_pago ENUM('EFECTIVO', 'TARJETA', 'TRANSFERENCIA', 'OTRO') NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_cobros_venta FOREIGN KEY (venta_id)
        REFERENCES ventas_tienda(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT chk_cobros_importe CHECK (importe > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS devoluciones (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    linea_venta_id BIGINT UNSIGNED NOT NULL,
    cantidad DECIMAL(15,6) UNSIGNED NOT NULL,
    motivo VARCHAR(255) NOT NULL,
    fecha_hora DATETIME NOT NULL,
    empleado_id BIGINT UNSIGNED NOT NULL,
    importe_reintegrado DECIMAL(12,2) UNSIGNED NOT NULL,
    apta_para_reventa BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT fk_devoluciones_linea FOREIGN KEY (linea_venta_id)
        REFERENCES lineas_venta_tienda(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_devoluciones_empleado FOREIGN KEY (empleado_id)
        REFERENCES empleados(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT chk_devoluciones_cantidad CHECK (cantidad > 0),
    CONSTRAINT chk_devoluciones_importe CHECK (importe_reintegrado >= 0)
) ENGINE=InnoDB;

-- Aumenta la precisión en instalaciones previas sin perder datos existentes.
ALTER TABLE lineas_venta_tienda
    MODIFY COLUMN cantidad DECIMAL(15,6) UNSIGNED NOT NULL;
ALTER TABLE devoluciones
    MODIFY COLUMN cantidad DECIMAL(15,6) UNSIGNED NOT NULL;

CREATE TABLE IF NOT EXISTS incidencias (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    referencia VARCHAR(50) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    fecha_hora_apertura DATETIME NOT NULL,
    estacion_id BIGINT UNSIGNED NOT NULL,
    responsable_id BIGINT UNSIGNED NULL,
    estado ENUM('ABIERTA', 'EN_CURSO', 'RESUELTA') NOT NULL DEFAULT 'ABIERTA',
    PRIMARY KEY (id),
    UNIQUE KEY uq_incidencias_referencia (referencia),
    CONSTRAINT fk_incidencias_estacion FOREIGN KEY (estacion_id)
        REFERENCES estaciones(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_incidencias_responsable FOREIGN KEY (responsable_id)
        REFERENCES empleados(id) ON UPDATE RESTRICT ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS historial_precios (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    producto_id BIGINT UNSIGNED NOT NULL,
    precio_anterior DECIMAL(12,2) UNSIGNED NOT NULL,
    precio_nuevo DECIMAL(12,2) UNSIGNED NOT NULL,
    fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_historial_producto FOREIGN KEY (producto_id)
        REFERENCES productos(id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE=InnoDB;

DELIMITER $$

DROP TRIGGER IF EXISTS trg_surtidores_no_ultimo_delete$$
DROP TRIGGER IF EXISTS trg_surtidores_no_ultimo_update$$
DROP TRIGGER IF EXISTS trg_acuerdos_no_ultimo_proveedor_delete$$
DROP TRIGGER IF EXISTS trg_acuerdos_no_ultimo_producto_delete$$
DROP TRIGGER IF EXISTS trg_acuerdos_no_ultimo_update$$
DROP TRIGGER IF EXISTS trg_asignaciones_sin_solape_insert$$
DROP TRIGGER IF EXISTS trg_asignaciones_sin_solape_update$$
DROP TRIGGER IF EXISTS trg_cobros_no_superan_total_insert$$
DROP TRIGGER IF EXISTS trg_cobros_no_superan_total_update$$
DROP TRIGGER IF EXISTS trg_cobros_actualizar_estado_insert$$
DROP TRIGGER IF EXISTS trg_cobros_actualizar_estado_update$$
DROP TRIGGER IF EXISTS trg_cobros_actualizar_estado_delete$$
DROP TRIGGER IF EXISTS trg_devoluciones_no_superan_linea_insert$$
DROP TRIGGER IF EXISTS trg_incidencias_responsable_estacion_insert$$
DROP TRIGGER IF EXISTS trg_incidencias_responsable_estacion_update$$
DROP TRIGGER IF EXISTS trg_empleados_supervisor_insert$$
DROP TRIGGER IF EXISTS trg_empleados_supervisor_update$$
DROP TRIGGER IF EXISTS trg_ventas_empleado_estacion_insert$$
DROP TRIGGER IF EXISTS trg_ventas_empleado_estacion_update$$
DROP TRIGGER IF EXISTS trg_devoluciones_no_superan_linea_update$$
DROP TRIGGER IF EXISTS trg_lineas_importe_calculado_insert$$
DROP TRIGGER IF EXISTS trg_lineas_importe_calculado_update$$
DROP TRIGGER IF EXISTS trg_devoluciones_empleado_estacion_insert$$
DROP TRIGGER IF EXISTS trg_devoluciones_empleado_estacion_update$$
DROP TRIGGER IF EXISTS trg_productos_modalidad_estable$$
DROP TRIGGER IF EXISTS trg_fichas_estacion_estable$$
DROP TRIGGER IF EXISTS trg_tarjetas_no_reasignar$$

CREATE TRIGGER trg_surtidores_no_ultimo_delete
BEFORE DELETE ON surtidores
FOR EACH ROW
BEGIN
    IF (SELECT COUNT(*) FROM surtidores WHERE estacion_id = OLD.estacion_id) <= 1 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'No se puede retirar el ultimo surtidor de una estacion';
    END IF;
END$$

CREATE TRIGGER trg_surtidores_no_ultimo_update
BEFORE UPDATE ON surtidores
FOR EACH ROW
BEGIN
    IF NEW.estacion_id <> OLD.estacion_id
       AND (SELECT COUNT(*) FROM surtidores
            WHERE estacion_id = OLD.estacion_id) <= 1 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'No se puede trasladar el ultimo surtidor de una estacion';
    END IF;
END$$

CREATE TRIGGER trg_acuerdos_no_ultimo_proveedor_delete
BEFORE DELETE ON acuerdos_suministro
FOR EACH ROW
BEGIN
    IF (SELECT COUNT(*) FROM acuerdos_suministro WHERE proveedor_id = OLD.proveedor_id) <= 1 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'No se puede retirar el ultimo acuerdo del proveedor';
    END IF;
END$$

CREATE TRIGGER trg_acuerdos_no_ultimo_producto_delete
BEFORE DELETE ON acuerdos_suministro
FOR EACH ROW
BEGIN
    IF (SELECT COUNT(*) FROM acuerdos_suministro WHERE producto_id = OLD.producto_id) <= 1 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'No se puede retirar el ultimo acuerdo del producto';
    END IF;
END$$

CREATE TRIGGER trg_acuerdos_no_ultimo_update
BEFORE UPDATE ON acuerdos_suministro
FOR EACH ROW
BEGIN
    IF NEW.proveedor_id <> OLD.proveedor_id
       AND (SELECT COUNT(*) FROM acuerdos_suministro
            WHERE proveedor_id = OLD.proveedor_id) <= 1 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'No se puede trasladar el ultimo acuerdo del proveedor';
    END IF;

    IF NEW.producto_id <> OLD.producto_id
       AND (SELECT COUNT(*) FROM acuerdos_suministro
            WHERE producto_id = OLD.producto_id) <= 1 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'No se puede trasladar el ultimo acuerdo del producto';
    END IF;
END$$

CREATE TRIGGER trg_asignaciones_sin_solape_insert
BEFORE INSERT ON asignaciones_funciones
FOR EACH ROW
BEGIN
    IF EXISTS (
        SELECT 1
        FROM asignaciones_funciones existente
        WHERE existente.empleado_id = NEW.empleado_id
          AND existente.tipo = NEW.tipo
          AND (existente.fecha_fin IS NULL OR existente.fecha_fin >= NEW.fecha_inicio)
          AND (NEW.fecha_fin IS NULL OR NEW.fecha_fin >= existente.fecha_inicio)
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'La misma funcion no puede solaparse para el empleado';
    END IF;
END$$

CREATE TRIGGER trg_asignaciones_sin_solape_update
BEFORE UPDATE ON asignaciones_funciones
FOR EACH ROW
BEGIN
    IF EXISTS (
        SELECT 1
        FROM asignaciones_funciones existente
        WHERE existente.id <> NEW.id
          AND existente.empleado_id = NEW.empleado_id
          AND existente.tipo = NEW.tipo
          AND (existente.fecha_fin IS NULL OR existente.fecha_fin >= NEW.fecha_inicio)
          AND (NEW.fecha_fin IS NULL OR NEW.fecha_fin >= existente.fecha_inicio)
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'La misma funcion no puede solaparse para el empleado';
    END IF;
END$$

CREATE TRIGGER trg_cobros_no_superan_total_insert
BEFORE INSERT ON cobros_tienda
FOR EACH ROW
BEGIN
    DECLARE total_venta DECIMAL(12,2);
    DECLARE total_cobrado DECIMAL(12,2);
    SELECT COALESCE(SUM(importe), 0) INTO total_cobrado
    FROM cobros_tienda WHERE venta_id = NEW.venta_id;
    SELECT COALESCE(SUM(importe), 0) INTO total_venta
    FROM lineas_venta_tienda WHERE venta_id = NEW.venta_id;
    IF total_cobrado + NEW.importe > total_venta THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Los cobros no pueden superar el importe total de la venta';
    END IF;
END$$

CREATE TRIGGER trg_cobros_no_superan_total_update
BEFORE UPDATE ON cobros_tienda
FOR EACH ROW
BEGIN
    DECLARE total_venta DECIMAL(12,2);
    DECLARE total_cobrado DECIMAL(12,2);
    SELECT COALESCE(SUM(importe), 0) INTO total_cobrado
    FROM cobros_tienda WHERE venta_id = NEW.venta_id AND id <> NEW.id;
    SELECT COALESCE(SUM(importe), 0) INTO total_venta
    FROM lineas_venta_tienda WHERE venta_id = NEW.venta_id;
    IF total_cobrado + NEW.importe > total_venta THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Los cobros no pueden superar el importe total de la venta';
    END IF;
END$$

CREATE TRIGGER trg_cobros_actualizar_estado_insert
AFTER INSERT ON cobros_tienda
FOR EACH ROW
BEGIN
    DECLARE total_venta DECIMAL(12,2);
    DECLARE total_cobrado DECIMAL(12,2);
    SELECT COALESCE(SUM(importe), 0) INTO total_cobrado
    FROM cobros_tienda WHERE venta_id = NEW.venta_id;
    SELECT COALESCE(SUM(importe), 0) INTO total_venta
    FROM lineas_venta_tienda WHERE venta_id = NEW.venta_id;
    UPDATE ventas_tienda
    SET estado_cobro = CASE
        WHEN total_cobrado = 0 THEN 'PENDIENTE'
        WHEN total_cobrado < total_venta THEN 'PARCIAL'
        ELSE 'PAGADA'
    END
    WHERE id = NEW.venta_id;
END$$

CREATE TRIGGER trg_cobros_actualizar_estado_update
AFTER UPDATE ON cobros_tienda
FOR EACH ROW
BEGIN
    DECLARE total_venta DECIMAL(12,2);
    DECLARE total_cobrado DECIMAL(12,2);

    SELECT COALESCE(SUM(importe), 0) INTO total_cobrado
    FROM cobros_tienda WHERE venta_id = NEW.venta_id;
    SELECT COALESCE(SUM(importe), 0) INTO total_venta
    FROM lineas_venta_tienda WHERE venta_id = NEW.venta_id;
    UPDATE ventas_tienda
    SET estado_cobro = CASE
        WHEN total_cobrado = 0 THEN 'PENDIENTE'
        WHEN total_cobrado < total_venta THEN 'PARCIAL'
        ELSE 'PAGADA'
    END
    WHERE id = NEW.venta_id;

    IF OLD.venta_id <> NEW.venta_id THEN
        SELECT COALESCE(SUM(importe), 0) INTO total_cobrado
        FROM cobros_tienda WHERE venta_id = OLD.venta_id;
        SELECT COALESCE(SUM(importe), 0) INTO total_venta
        FROM lineas_venta_tienda WHERE venta_id = OLD.venta_id;
        UPDATE ventas_tienda
        SET estado_cobro = CASE
            WHEN total_cobrado = 0 THEN 'PENDIENTE'
            WHEN total_cobrado < total_venta THEN 'PARCIAL'
            ELSE 'PAGADA'
        END
        WHERE id = OLD.venta_id;
    END IF;
END$$

CREATE TRIGGER trg_cobros_actualizar_estado_delete
AFTER DELETE ON cobros_tienda
FOR EACH ROW
BEGIN
    DECLARE total_venta DECIMAL(12,2);
    DECLARE total_cobrado DECIMAL(12,2);

    SELECT COALESCE(SUM(importe), 0) INTO total_cobrado
    FROM cobros_tienda WHERE venta_id = OLD.venta_id;
    SELECT COALESCE(SUM(importe), 0) INTO total_venta
    FROM lineas_venta_tienda WHERE venta_id = OLD.venta_id;
    UPDATE ventas_tienda
    SET estado_cobro = CASE
        WHEN total_cobrado = 0 THEN 'PENDIENTE'
        WHEN total_cobrado < total_venta THEN 'PARCIAL'
        ELSE 'PAGADA'
    END
    WHERE id = OLD.venta_id;
END$$

CREATE TRIGGER trg_devoluciones_no_superan_linea_insert
BEFORE INSERT ON devoluciones
FOR EACH ROW
BEGIN
    DECLARE cantidad_comprada DECIMAL(15,6);
    DECLARE cantidad_devuelta DECIMAL(15,6);
    DECLARE importe_linea DECIMAL(12,2);
    DECLARE importe_devuelto DECIMAL(12,2);
    DECLARE estado_venta VARCHAR(20);
    SELECT v.estado_cobro INTO estado_venta
    FROM lineas_venta_tienda l
    JOIN ventas_tienda v ON v.id = l.venta_id
    WHERE l.id = NEW.linea_venta_id;
    IF estado_venta <> 'PAGADA' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Solo se pueden devolver lineas de una venta pagada';
    END IF;
    SELECT cantidad, importe INTO cantidad_comprada, importe_linea
    FROM lineas_venta_tienda WHERE id = NEW.linea_venta_id;
    SELECT COALESCE(SUM(cantidad), 0) INTO cantidad_devuelta
    FROM devoluciones WHERE linea_venta_id = NEW.linea_venta_id;
    SELECT COALESCE(SUM(importe_reintegrado), 0) INTO importe_devuelto
    FROM devoluciones WHERE linea_venta_id = NEW.linea_venta_id;
    IF cantidad_devuelta + NEW.cantidad > cantidad_comprada THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'La cantidad devuelta no puede superar la comprada';
    END IF;
    IF importe_devuelto + NEW.importe_reintegrado > importe_linea THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'El reintegro no puede superar el importe de la linea';
    END IF;
END$$

CREATE TRIGGER trg_incidencias_responsable_estacion_insert
BEFORE INSERT ON incidencias
FOR EACH ROW
BEGIN
    IF NEW.responsable_id IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM empleados
        WHERE id = NEW.responsable_id AND estacion_id = NEW.estacion_id
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'El responsable debe pertenecer a la estacion de la incidencia';
    END IF;
END$$

CREATE TRIGGER trg_incidencias_responsable_estacion_update
BEFORE UPDATE ON incidencias
FOR EACH ROW
BEGIN
    IF NEW.responsable_id IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM empleados
        WHERE id = NEW.responsable_id AND estacion_id = NEW.estacion_id
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'El responsable debe pertenecer a la estacion de la incidencia';
    END IF;
END$$

CREATE TRIGGER trg_empleados_supervisor_insert
BEFORE INSERT ON empleados
FOR EACH ROW
BEGIN
    IF NEW.supervisor_id IS NOT NULL AND NEW.supervisor_id = NEW.id THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Un empleado no puede supervisarse a si mismo';
    END IF;
END$$

CREATE TRIGGER trg_empleados_supervisor_update
BEFORE UPDATE ON empleados
FOR EACH ROW
BEGIN
    IF NEW.supervisor_id IS NOT NULL AND NEW.supervisor_id = NEW.id THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Un empleado no puede supervisarse a si mismo';
    END IF;
END$$

CREATE TRIGGER trg_ventas_empleado_estacion_insert
BEFORE INSERT ON ventas_tienda
FOR EACH ROW
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM empleados
        WHERE id = NEW.empleado_id AND estacion_id = NEW.estacion_id
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'El empleado registrador debe pertenecer a la estacion de la venta';
    END IF;
END$$

CREATE TRIGGER trg_ventas_empleado_estacion_update
BEFORE UPDATE ON ventas_tienda
FOR EACH ROW
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM empleados
        WHERE id = NEW.empleado_id AND estacion_id = NEW.estacion_id
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'El empleado registrador debe pertenecer a la estacion de la venta';
    END IF;
END$$

CREATE TRIGGER trg_devoluciones_no_superan_linea_update
BEFORE UPDATE ON devoluciones
FOR EACH ROW
BEGIN
    DECLARE cantidad_comprada DECIMAL(15,6);
    DECLARE cantidad_devuelta DECIMAL(15,6);
    DECLARE importe_linea DECIMAL(12,2);
    DECLARE importe_devuelto DECIMAL(12,2);
    DECLARE estado_venta VARCHAR(20);
    SELECT v.estado_cobro INTO estado_venta
    FROM lineas_venta_tienda l
    JOIN ventas_tienda v ON v.id = l.venta_id
    WHERE l.id = NEW.linea_venta_id;
    IF estado_venta <> 'PAGADA' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Solo se pueden devolver lineas de una venta pagada';
    END IF;
    SELECT cantidad, importe INTO cantidad_comprada, importe_linea
    FROM lineas_venta_tienda WHERE id = NEW.linea_venta_id;
    SELECT COALESCE(SUM(cantidad), 0) INTO cantidad_devuelta
    FROM devoluciones
    WHERE linea_venta_id = NEW.linea_venta_id AND id <> NEW.id;
    SELECT COALESCE(SUM(importe_reintegrado), 0) INTO importe_devuelto
    FROM devoluciones
    WHERE linea_venta_id = NEW.linea_venta_id AND id <> NEW.id;
    IF cantidad_devuelta + NEW.cantidad > cantidad_comprada THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'La cantidad devuelta no puede superar la comprada';
    END IF;
    IF importe_devuelto + NEW.importe_reintegrado > importe_linea THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'El reintegro no puede superar el importe de la linea';
    END IF;
END$$

CREATE TRIGGER trg_lineas_importe_calculado_insert
BEFORE INSERT ON lineas_venta_tienda
FOR EACH ROW
BEGIN
    IF NEW.importe <> ROUND(NEW.cantidad * NEW.precio_unitario, 2) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'El importe de la linea debe coincidir con cantidad por precio';
    END IF;
END$$

CREATE TRIGGER trg_lineas_importe_calculado_update
BEFORE UPDATE ON lineas_venta_tienda
FOR EACH ROW
BEGIN
    IF NEW.importe <> ROUND(NEW.cantidad * NEW.precio_unitario, 2) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'El importe de la linea debe coincidir con cantidad por precio';
    END IF;
END$$

CREATE TRIGGER trg_devoluciones_empleado_estacion_insert
BEFORE INSERT ON devoluciones
FOR EACH ROW
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM lineas_venta_tienda l
        JOIN ventas_tienda v ON v.id = l.venta_id
        JOIN empleados e ON e.id = NEW.empleado_id
        WHERE l.id = NEW.linea_venta_id
          AND e.estacion_id = v.estacion_id
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'El empleado que acepta la devolucion debe pertenecer a la estacion de la venta';
    END IF;
END$$

CREATE TRIGGER trg_devoluciones_empleado_estacion_update
BEFORE UPDATE ON devoluciones
FOR EACH ROW
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM lineas_venta_tienda l
        JOIN ventas_tienda v ON v.id = l.venta_id
        JOIN empleados e ON e.id = NEW.empleado_id
        WHERE l.id = NEW.linea_venta_id
          AND e.estacion_id = v.estacion_id
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'El empleado que acepta la devolucion debe pertenecer a la estacion de la venta';
    END IF;
END$$

CREATE TRIGGER trg_productos_modalidad_estable
BEFORE UPDATE ON productos
FOR EACH ROW
BEGIN
    IF NEW.modalidad <> OLD.modalidad THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'La modalidad del producto no puede cambiar';
    END IF;
END$$

CREATE TRIGGER trg_fichas_estacion_estable
BEFORE UPDATE ON fichas
FOR EACH ROW
BEGIN
    IF NEW.estacion_id <> OLD.estacion_id THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'La ficha no puede trasladarse a otra estacion';
    END IF;
END$$

CREATE TRIGGER trg_tarjetas_no_reasignar
BEFORE UPDATE ON tarjetas_fidelizacion
FOR EACH ROW
BEGIN
    IF OLD.cliente_id IS NOT NULL
       AND (NEW.cliente_id IS NULL
            OR NEW.cliente_id <> OLD.cliente_id
            OR NEW.fecha_asignacion IS NULL
            OR NEW.fecha_asignacion <> OLD.fecha_asignacion) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Una tarjeta ya asignada no puede reasignarse ni quedar sin titular';
    END IF;
END$$

DELIMITER ;
