USE gasolinera;

DELIMITER $$

DROP TRIGGER IF EXISTS trg_productos_historial_precio$$

-- Registra únicamente cambios confirmados de precio de venta.
-- La creación no activa este trigger y no se crea una entrada si el precio no cambia.
CREATE TRIGGER trg_productos_historial_precio
AFTER UPDATE ON productos
FOR EACH ROW
BEGIN
    IF NOT (NEW.precio_venta_vigente <=> OLD.precio_venta_vigente)
       AND NEW.precio_venta_vigente <> OLD.precio_venta_vigente THEN
        INSERT INTO historial_precios
            (producto_id, precio_anterior, precio_nuevo, fecha_hora)
        VALUES
            (NEW.id, OLD.precio_venta_vigente,
             NEW.precio_venta_vigente, CURRENT_TIMESTAMP);
    END IF;
END$$

DELIMITER ;
