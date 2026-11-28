import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Cobro parcial o total asociado a una venta de tienda.
 *
 * Los cobros no modifican el importe ni las líneas de la venta. Su suma se
 * utiliza para decidir si la venta pasa a estar parcialmente pagada o pagada.
 */
public class CobroTienda extends Pago {
    private final VentaTienda venta;

    /**
     * Crea un cobro válido. La venta lo registra mediante su operación propia.
     */
    CobroTienda(VentaTienda venta, BigDecimal importe,
                LocalDateTime fechaHora, MedioPago medioPago) {
        super(importe, fechaHora, medioPago);
        try {
            this.venta = Objects.requireNonNull(
                    venta, "El cobro necesita una venta");
            Objects.requireNonNull(
                    fechaHora, "La fecha y hora del cobro son obligatorias");
            Objects.requireNonNull(
                    medioPago, "El medio de pago es obligatorio");
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo crear el cobro de tienda ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve la venta a la que pertenece el cobro.
     */
    public VentaTienda getVenta() {
        return venta;
    }

    /**
     * Devuelve el importe cobrado.
     */
    public BigDecimal getImporte() {
        return getImportePago();
    }

    /**
     * Devuelve la fecha y hora del cobro.
     */
    public LocalDateTime getFechaHora() {
        return getFechaHoraPago();
    }

    /**
     * Devuelve el medio de pago.
     */
    public MedioPago getMedioPago() {
        return super.getMedioPago();
    }
}
