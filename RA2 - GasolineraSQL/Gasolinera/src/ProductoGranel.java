import java.math.BigDecimal;
import java.util.Objects;

/**
 * Producto vendido a granel por kilogramos.
 */
public class ProductoGranel extends Producto {
    private static final int MAXIMA_PRECISION_PESADA = 6;
    private final int precisionPesada;

    /**
     * Crea un producto a granel activo.
     */
    public ProductoGranel(String referencia, String descripcion,
                          BigDecimal precioVentaVigente,
                          int precisionPesada) {
        super(referencia, descripcion, precioVentaVigente);
        this.precisionPesada = validarPrecisionPesada(precisionPesada);
    }

    /**
     * Crea un producto a granel con un estado concreto.
     */
    public ProductoGranel(String referencia, String descripcion,
                          BigDecimal precioVentaVigente,
                          EstadoComercializacion estado,
                          int precisionPesada) {
        super(referencia, descripcion, precioVentaVigente, estado);
        this.precisionPesada = validarPrecisionPesada(precisionPesada);
    }

    /**
     * Valida la cantidad máxima de decimales admitida por la pesada.
     */
    private int validarPrecisionPesada(int precisionPesada) {
        try {
            if (precisionPesada < 0
                    || precisionPesada > MAXIMA_PRECISION_PESADA) {
                throw new IllegalArgumentException(
                        "La precisión de pesada debe estar entre 0 y "
                                + MAXIMA_PRECISION_PESADA + " decimales");
            }
            return precisionPesada;
        } catch (IllegalArgumentException e) {
            System.err.println("No se pudo crear el producto a granel ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    @Override
    public ModalidadProducto getModalidad() {
        return ModalidadProducto.GRANEL;
    }

    /**
     * Comprueba que la cantidad sea positiva y respete la precisión admitida.
     */
    @Override
    public boolean esCantidadValida(BigDecimal cantidad) {
        if (cantidad == null) {
            return false;
        }
        if (cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        int escalaReal = Math.max(0, cantidad.stripTrailingZeros().scale());
        return escalaReal <= precisionPesada;
    }

    /**
     * Valida una cantidad vendida a granel.
     */
    @Override
    public void validarCantidad(BigDecimal cantidad) {
        try {
            Objects.requireNonNull(cantidad, "La cantidad es obligatoria");
            if (!esCantidadValida(cantidad)) {
                throw new IllegalArgumentException(
                        "La cantidad no respeta la precisión de pesada de "
                                + precisionPesada + " decimales");
            }
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("Cantidad no válida para el producto a granel ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve la precisión de pesada admitida, expresada en decimales.
     */
    public int getPrecisionPesada() {
        return precisionPesada;
    }

    /**
     * Devuelve la precisión de pesada admitida.
     */
    public int getPrecision() {
        return precisionPesada;
    }
}
