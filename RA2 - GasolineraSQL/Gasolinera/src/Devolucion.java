import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Devolución parcial o total de una línea de venta pagada.
 *
 * El importe se conserva como reintegro independiente de los cobros recibidos
 * por la venta original.
 */
public class Devolucion {
    private final LineaVentaTienda lineaVenta;
    private final BigDecimal cantidad;
    private final String motivo;
    private final LocalDateTime fechaHora;
    private final Empleado empleado;
    private final BigDecimal importeReintegrado;
    private final boolean aptaParaReventa;

    /**
     * Crea una devolución validada. La línea la registra mediante su operación
     * propia para poder comprobar las devoluciones anteriores.
     */
    Devolucion(LineaVentaTienda lineaVenta, BigDecimal cantidad, String motivo,
               LocalDateTime fechaHora, Empleado empleado,
               BigDecimal importeReintegrado, boolean aptaParaReventa) {
        try {
            this.lineaVenta = Objects.requireNonNull(
                    lineaVenta, "La devolución necesita una línea de venta");
            Objects.requireNonNull(cantidad, "La cantidad devuelta es obligatoria");
            lineaVenta.getProducto().validarCantidad(cantidad);
            this.cantidad = cantidad;

            if (motivo == null || motivo.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "El motivo de la devolución es obligatorio");
            }
            this.motivo = motivo.trim();
            this.fechaHora = Objects.requireNonNull(
                    fechaHora, "La fecha y hora de la devolución son obligatorias");
            this.empleado = Objects.requireNonNull(
                    empleado, "El empleado que acepta la devolución es obligatorio");

            VentaTienda venta = Objects.requireNonNull(
                    lineaVenta.getVenta(), "La línea debe pertenecer a una venta");
            if (venta.getEstadoCobro() != EstadoCobroVenta.PAGADA) {
                throw new IllegalArgumentException(
                        "Solo se pueden devolver líneas de una venta pagada");
            }
            if (empleado.getEstacion() != venta.getEstacion()) {
                throw new IllegalArgumentException(
                        "El empleado debe estar adscrito a la estación de la venta");
            }

            Objects.requireNonNull(
                    importeReintegrado, "El importe reintegrado es obligatorio");
            if (importeReintegrado.compareTo(BigDecimal.ZERO) < 0
                    || importeReintegrado.compareTo(lineaVenta.getImporte()) > 0) {
                throw new IllegalArgumentException(
                        "El importe reintegrado debe estar entre cero y el importe de la línea");
            }
            this.importeReintegrado = importeReintegrado.setScale(
                    Producto.ESCALA_MONETARIA,
                    Producto.REDONDEO_MONETARIO);
            this.aptaParaReventa = aptaParaReventa;
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo registrar la devolución ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve la línea concreta de la venta a la que corresponde.
     */
    public LineaVentaTienda getLineaVenta() {
        return lineaVenta;
    }

    /**
     * Devuelve la venta original.
     */
    public VentaTienda getVenta() {
        return lineaVenta.getVenta();
    }

    /**
     * Devuelve la cantidad aceptada en esta devolución.
     */
    public BigDecimal getCantidad() {
        return cantidad;
    }

    /**
     * Devuelve el motivo indicado para la devolución.
     */
    public String getMotivo() {
        return motivo;
    }

    /**
     * Devuelve la fecha y hora en que se aceptó la devolución.
     */
    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    /**
     * Devuelve el empleado que aceptó la devolución.
     */
    public Empleado getEmpleado() {
        return empleado;
    }

    /**
     * Devuelve el importe reintegrado, independiente de los cobros de la venta.
     */
    public BigDecimal getImporteReintegrado() {
        return importeReintegrado;
    }

    /**
     * Indica si la mercancía devuelta es apta para volver a venderse.
     */
    public boolean isAptaParaReventa() {
        return aptaParaReventa;
    }
}
