import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Representación común de los cobros registrados por la aplicación.
 *
 * Los pagos históricos de repostaje pueden no disponer de fecha y hora
 * separadas ni de medio de pago. Por ello esos datos son opcionales en el
 * modelo común y las subclases deben informar la información disponible.
 */
public abstract class Pago {
    private BigDecimal importe;
    private LocalDateTime fechaHora;
    private MedioPago medioPago;

    /**
     * Inicializa un pago antiguo sin aplicar las reglas nuevas al registro
     * histórico. Las subclases antiguas informan sus datos mediante sus getters.
     */
    protected Pago() {
        this.importe = null;
        this.fechaHora = null;
        this.medioPago = null;
    }

    /**
     * Crea un pago con todos los datos disponibles.
     */
    protected Pago(BigDecimal importe, LocalDateTime fechaHora,
                   MedioPago medioPago) {
        try {
            if (importe == null
                    || importe.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "El importe del pago debe ser mayor que cero");
            }
            establecerDatos(importe, fechaHora, medioPago);
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo crear el pago ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Establece los datos comunes de un pago de forma normalizada.
     */
    protected void establecerDatos(BigDecimal importe,
                                   LocalDateTime fechaHora,
                                   MedioPago medioPago) {
        this.importe = importe.setScale(
                Producto.ESCALA_MONETARIA,
                Producto.REDONDEO_MONETARIO);
        this.fechaHora = fechaHora;
        this.medioPago = medioPago;
    }

    /**
     * Devuelve el importe normalizado del pago.
     */
    public BigDecimal getImportePago() {
        return importe;
    }

    /**
     * Devuelve la fecha y hora, o null si el registro histórico no la tenía.
     */
    public LocalDateTime getFechaHoraPago() {
        return fechaHora;
    }

    /**
     * Devuelve el medio de pago, o null si el registro histórico no lo tenía.
     */
    public MedioPago getMedioPago() {
        return medioPago;
    }
}
