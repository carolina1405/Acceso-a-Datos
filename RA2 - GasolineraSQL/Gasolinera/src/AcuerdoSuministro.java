import java.math.BigDecimal;
import java.util.Objects;

/**
 * Acuerdo vigente entre un proveedor y un producto del catálogo.
 *
 * Conserva la referencia usada por el proveedor, el precio de compra acordado
 * y el plazo habitual de entrega. Un acuerdo pertenece a una única pareja
 * proveedor-producto y no mantiene un historial de acuerdos anteriores.
 */
public class AcuerdoSuministro {
    private final Proveedor proveedor;
    private final Producto producto;
    private String referenciaProveedor;
    private BigDecimal precioCompra;
    private int plazoEntregaDias;

    /**
     * Crea un acuerdo de suministro válido.
     */
    AcuerdoSuministro(Proveedor proveedor, Producto producto,
                      String referenciaProveedor,
                      BigDecimal precioCompra,
                      int plazoEntregaDias) {
        try {
            this.proveedor = Objects.requireNonNull(
                    proveedor, "El proveedor es obligatorio");
            this.producto = Objects.requireNonNull(
                    producto, "El producto es obligatorio");
            this.referenciaProveedor = validarReferenciaProveedor(
                    referenciaProveedor);
            this.precioCompra = validarPrecioCompra(precioCompra);
            this.plazoEntregaDias = validarPlazoEntrega(plazoEntregaDias);
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo crear el acuerdo de suministro (" 
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Valida la referencia que el proveedor utiliza para identificar el producto.
     */
    private String validarReferenciaProveedor(String referencia) {
        if (referencia == null || referencia.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "La referencia del proveedor es obligatoria");
        }
        return referencia.trim();
    }

    /**
     * Valida que el precio de compra sea positivo.
     */
    private BigDecimal validarPrecioCompra(BigDecimal precio) {
        BigDecimal precioNormalizado = Objects.requireNonNull(
                precio, "El precio de compra acordado es obligatorio");
        if (precioNormalizado.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "El precio de compra acordado debe ser mayor que cero");
        }
        return precioNormalizado.setScale(
                Producto.ESCALA_MONETARIA, Producto.REDONDEO_MONETARIO);
    }

    /**
     * Valida que el plazo de entrega sea positivo.
     */
    private int validarPlazoEntrega(int plazoEntregaDias) {
        if (plazoEntregaDias < 1) {
            throw new IllegalArgumentException(
                    "El plazo habitual de entrega debe ser de al menos un día");
        }
        return plazoEntregaDias;
    }

    /**
     * Devuelve el proveedor del acuerdo.
     */
    public Proveedor getProveedor() {
        return proveedor;
    }

    /**
     * Devuelve el producto del acuerdo.
     */
    public Producto getProducto() {
        return producto;
    }

    /**
     * Devuelve la referencia comercial utilizada por el proveedor.
     */
    public String getReferenciaProveedor() {
        return referenciaProveedor;
    }

    /**
     * Modifica la referencia utilizada por el proveedor.
     */
    public void setReferenciaProveedor(String referenciaProveedor) {
        try {
            this.referenciaProveedor =
                    validarReferenciaProveedor(referenciaProveedor);
        } catch (IllegalArgumentException e) {
            System.err.println("No se pudo modificar la referencia del proveedor ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve el precio de compra acordado.
     */
    public BigDecimal getPrecioCompra() {
        return precioCompra;
    }

    /**
     * Modifica el precio de compra acordado.
     */
    public void setPrecioCompra(BigDecimal precioCompra) {
        try {
            this.precioCompra = validarPrecioCompra(precioCompra);
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo modificar el precio de compra ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve el plazo habitual de entrega en días.
     */
    public int getPlazoEntregaDias() {
        return plazoEntregaDias;
    }

    /**
     * Modifica el plazo habitual de entrega.
     */
    public void setPlazoEntregaDias(int plazoEntregaDias) {
        try {
            this.plazoEntregaDias = validarPlazoEntrega(plazoEntregaDias);
        } catch (IllegalArgumentException e) {
            System.err.println("No se pudo modificar el plazo de entrega ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }
}
