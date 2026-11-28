import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Producto del catálogo de la tienda.
 *
 * Cada producto tiene una referencia comercial estable y conserva su modalidad
 * de venta durante toda su vida comercial. Las subclases definen cómo se
 * valida la cantidad y cómo se calcula el importe de una línea de ticket.
 */
public abstract class Producto implements Comparable<Producto> {
    public static final int ESCALA_MONETARIA = 2;
    public static final RoundingMode REDONDEO_MONETARIO = RoundingMode.HALF_UP;

    private final String referencia;
    private String descripcion;
    private BigDecimal precioVentaVigente;
    private EstadoComercializacion estado;

    /**
     * Crea un producto activo en el catálogo.
     */
    protected Producto(String referencia, String descripcion,
                       BigDecimal precioVentaVigente) {
        this(referencia, descripcion, precioVentaVigente,
                EstadoComercializacion.ACTIVO);
    }

    /**
     * Crea un producto con el estado de comercialización indicado.
     */
    protected Producto(String referencia, String descripcion,
                       BigDecimal precioVentaVigente,
                       EstadoComercializacion estado) {
        try {
            if (referencia == null || referencia.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "La referencia comercial es obligatoria");
            }
            if (descripcion == null || descripcion.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "La descripción es obligatoria");
            }

            this.referencia = referencia.trim();
            this.descripcion = descripcion.trim();
            this.precioVentaVigente = validarPrecio(precioVentaVigente);
            this.estado = Objects.requireNonNull(
                    estado, "El estado de comercialización es obligatorio");
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo crear el producto (" 
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Valida que el precio sea informado y mayor que cero.
     */
    protected final BigDecimal validarPrecio(BigDecimal precio) {
        try {
            BigDecimal precioNormalizado = Objects.requireNonNull(
                    precio, "El precio de venta vigente es obligatorio");
            if (precioNormalizado.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "El precio de venta vigente debe ser mayor que cero");
            }
            return precioNormalizado.setScale(
                    ESCALA_MONETARIA, REDONDEO_MONETARIO);
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo validar el precio del producto (" 
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve la modalidad de venta definida por la subclase.
     */
    public abstract ModalidadProducto getModalidad();

    /**
     * Indica si la cantidad indicada puede venderse en esta modalidad.
     */
    public abstract boolean esCantidadValida(BigDecimal cantidad);

    /**
     * Valida la cantidad o lanza una excepción si no es compatible con
     * la modalidad del producto.
     */
    public abstract void validarCantidad(BigDecimal cantidad);

    /**
     * Calcula el importe de una línea usando la cantidad y el precio vigente.
     */
    public final BigDecimal calcularImporte(BigDecimal cantidad) {
        try {
            validarCantidad(cantidad);
            return precioVentaVigente.multiply(cantidad).setScale(
                    ESCALA_MONETARIA, REDONDEO_MONETARIO);
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo calcular el importe del producto "
                    + referencia + " (" + e.getClass().getSimpleName() + "): "
                    + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve la referencia comercial única del producto.
     */
    public String getReferencia() {
        return referencia;
    }

    /**
     * Devuelve la referencia comercial del producto.
     */
    public String getReferenciaComercial() {
        return referencia;
    }

    /**
     * Devuelve el identificador comercial usado también por el negocio.
     */
    public String getCodigo() {
        return referencia;
    }

    /**
     * Devuelve la descripción del producto.
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Modifica la descripción del producto.
     */
    public void setDescripcion(String descripcion) {
        try {
            if (descripcion == null || descripcion.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "La descripción es obligatoria");
            }
            this.descripcion = descripcion.trim();
        } catch (IllegalArgumentException e) {
            System.err.println("No se pudo modificar la descripción (" 
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve el precio de venta vigente.
     */
    public BigDecimal getPrecioVentaVigente() {
        return precioVentaVigente;
    }

    /**
     * Devuelve el precio de venta vigente.
     */
    public BigDecimal getPrecioVenta() {
        return precioVentaVigente;
    }

    /**
     * Actualiza el precio de venta vigente.
     */
    public void setPrecioVentaVigente(BigDecimal precioVentaVigente) {
        this.precioVentaVigente = validarPrecio(precioVentaVigente);
    }

    /**
     * Devuelve el estado de comercialización.
     */
    public EstadoComercializacion getEstado() {
        return estado;
    }

    /**
     * Devuelve el estado de comercialización del producto.
     */
    public EstadoComercializacion getEstadoComercializacion() {
        return estado;
    }

    /**
     * Cambia el estado del producto sin eliminarlo del catálogo.
     */
    public void setEstado(EstadoComercializacion estado) {
        try {
            this.estado = Objects.requireNonNull(
                    estado, "El estado de comercialización es obligatorio");
        } catch (NullPointerException e) {
            System.err.println("No se pudo cambiar el estado del producto (" 
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Indica si el producto permanece activo en el catálogo.
     */
    public boolean estaActivo() {
        return estado == EstadoComercializacion.ACTIVO;
    }

    /**
     * Ordena los productos por referencia comercial.
     */
    @Override
    public int compareTo(Producto otro) {
        Objects.requireNonNull(otro, "El producto es obligatorio");
        return referencia.compareToIgnoreCase(otro.referencia);
    }

    /**
     * Dos productos son iguales si tienen la misma referencia comercial.
     */
    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Producto
                && referencia.equals(((Producto) objeto).referencia);
    }

    @Override
    public int hashCode() {
        return Objects.hash(referencia);
    }

    @Override
    public String toString() {
        return referencia + "\t" + descripcion + "\t"
                + precioVentaVigente + "\t" + estado;
    }
}
