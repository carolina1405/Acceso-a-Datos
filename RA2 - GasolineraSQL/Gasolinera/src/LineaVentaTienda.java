import java.math.BigDecimal;
import java.util.Objects;

/**
 * Línea registrada dentro de una venta de tienda.
 *
 * Guarda la cantidad, el precio unitario aplicado y el importe calculado,
 * por lo que no depende de cambios posteriores en el catálogo.
 */
public class LineaVentaTienda {
    private final int numeroOrden;
    private final Producto producto;
    private final BigDecimal cantidad;
    private final BigDecimal precioUnitarioAplicado;
    private final BigDecimal importe;
    private VentaTienda venta;

    /**
     * Crea y valida una línea usando la modalidad del producto.
     */
    public LineaVentaTienda(int numeroOrden, Producto producto,
                            BigDecimal cantidad) {
        try {
            if (numeroOrden < 1) {
                throw new IllegalArgumentException(
                        "El número de orden debe ser positivo");
            }
            this.numeroOrden = numeroOrden;
            this.producto = Objects.requireNonNull(
                    producto, "La línea necesita un producto");
            Objects.requireNonNull(cantidad, "La cantidad es obligatoria");
            producto.validarCantidad(cantidad);
            this.cantidad = cantidad;
            this.precioUnitarioAplicado =
                    producto.getPrecioVentaVigente();
            this.importe = calcularImporte();
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo preparar la línea de venta ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Calcula el importe sin volver a consultar el precio actual del catálogo.
     */
    private BigDecimal calcularImporte() {
        return cantidad.multiply(precioUnitarioAplicado).setScale(
                Producto.ESCALA_MONETARIA,
                Producto.REDONDEO_MONETARIO);
    }

    /**
     * Asigna definitivamente la línea a su venta. No puede reutilizarse
     * en otro ticket.
     */
    void asignarAVenta(VentaTienda venta) {
        try {
            Objects.requireNonNull(venta, "La venta es obligatoria");
            if (this.venta != null && this.venta != venta) {
                throw new IllegalStateException(
                        "La línea ya pertenece a otra venta");
            }
            this.venta = venta;
        } catch (IllegalArgumentException | IllegalStateException
                 | NullPointerException e) {
            System.err.println("No se pudo asignar la línea a la venta ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve la venta registrada a la que pertenece, o null mientras
     * la línea todavía forma parte de un carrito no confirmado.
     */
    public VentaTienda getVenta() {
        return venta;
    }

    /**
     * Devuelve el número de orden dentro del ticket.
     */
    public int getNumeroOrden() {
        return numeroOrden;
    }

    /**
     * Devuelve el producto vendido.
     */
    public Producto getProducto() {
        return producto;
    }

    /**
     * Devuelve la cantidad vendida.
     */
    public BigDecimal getCantidad() {
        return cantidad;
    }

    /**
     * Devuelve el precio unitario realmente aplicado.
     */
    public BigDecimal getPrecioUnitarioAplicado() {
        return precioUnitarioAplicado;
    }

    /**
     * Devuelve el importe registrado en la línea.
     */
    public BigDecimal getImporte() {
        return importe;
    }
}
