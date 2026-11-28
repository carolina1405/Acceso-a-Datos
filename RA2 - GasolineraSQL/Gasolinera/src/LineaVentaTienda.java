import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
    private final List<Devolucion> devoluciones = new ArrayList<>();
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
     * Registra una devolución de esta línea si la venta está pagada y la
     * cantidad acumulada devuelta no supera la comprada.
     */
    public synchronized Devolucion registrarDevolucion(
            BigDecimal cantidad, String motivo, LocalDateTime fechaHora,
            Empleado empleado, boolean aptaParaReventa) {
        try {
            Objects.requireNonNull(cantidad, "La cantidad devuelta es obligatoria");
            producto.validarCantidad(cantidad);
            VentaTienda ventaRegistrada = Objects.requireNonNull(
                    venta, "La línea debe pertenecer a una venta registrada");
            if (ventaRegistrada.getEstadoCobro() != EstadoCobroVenta.PAGADA) {
                throw new IllegalStateException(
                        "Solo se pueden devolver líneas de una venta pagada");
            }
            if (empleado == null
                    || empleado.getEstacion() != ventaRegistrada.getEstacion()) {
                throw new IllegalArgumentException(
                        "El empleado debe estar adscrito a la estación de la venta");
            }

            BigDecimal cantidadAcumulada = getCantidadDevuelta().add(cantidad);
            if (cantidadAcumulada.compareTo(this.cantidad) > 0) {
                throw new IllegalArgumentException(
                        "La cantidad devuelta no puede superar la cantidad comprada");
            }

            BigDecimal importeYaReintegrado = devoluciones.stream()
                    .map(Devolucion::getImporteReintegrado)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal importeAcumulado = calcularImporteReintegrable(
                    cantidadAcumulada);
            BigDecimal importeReintegro = importeAcumulado
                    .subtract(importeYaReintegrado)
                    .setScale(Producto.ESCALA_MONETARIA,
                            Producto.REDONDEO_MONETARIO);
            if (importeReintegro.compareTo(BigDecimal.ZERO) < 0
                    || importeYaReintegrado.add(importeReintegro)
                    .compareTo(importe) > 0) {
                throw new IllegalStateException(
                        "El reintegro acumulado no puede superar el importe de la línea");
            }

            Devolucion devolucion = new Devolucion(
                    this, cantidad, motivo, fechaHora, empleado,
                    importeReintegro, aptaParaReventa);
            devoluciones.add(devolucion);
            return devolucion;
        } catch (IllegalArgumentException | IllegalStateException
                 | NullPointerException e) {
            System.err.println("No se pudo registrar la devolución de la línea ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Calcula el reintegro acumulado con el precio original de la línea.
     */
    private BigDecimal calcularImporteReintegrable(BigDecimal cantidadDevuelta) {
        return precioUnitarioAplicado.multiply(cantidadDevuelta).setScale(
                Producto.ESCALA_MONETARIA,
                Producto.REDONDEO_MONETARIO);
    }

    /**
     * Devuelve la cantidad total ya devuelta de esta línea.
     */
    public synchronized BigDecimal getCantidadDevuelta() {
        return devoluciones.stream()
                .map(Devolucion::getCantidad)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Devuelve una vista de solo lectura de las devoluciones de esta línea.
     */
    public synchronized List<Devolucion> getDevoluciones() {
        return Collections.unmodifiableList(new ArrayList<>(devoluciones));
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
