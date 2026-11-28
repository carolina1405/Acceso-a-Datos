import java.math.BigDecimal;
import java.util.Objects;

/**
 * Producto vendido por unidades completas.
 */
public class ProductoEnvasado extends Producto {
    private final String formatoEnvase;

    /**
     * Crea un producto envasado activo.
     */
    public ProductoEnvasado(String referencia, String descripcion,
                            BigDecimal precioVentaVigente,
                            String formatoEnvase) {
        super(referencia, descripcion, precioVentaVigente);
        this.formatoEnvase = validarFormatoEnvase(formatoEnvase);
    }

    /**
     * Crea un producto envasado con un estado concreto.
     */
    public ProductoEnvasado(String referencia, String descripcion,
                            BigDecimal precioVentaVigente,
                            EstadoComercializacion estado,
                            String formatoEnvase) {
        super(referencia, descripcion, precioVentaVigente, estado);
        this.formatoEnvase = validarFormatoEnvase(formatoEnvase);
    }

    /**
     * Valida el formato del envase.
     */
    private String validarFormatoEnvase(String formatoEnvase) {
        try {
            if (formatoEnvase == null || formatoEnvase.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "El formato del envase es obligatorio");
            }
            return formatoEnvase.trim();
        } catch (IllegalArgumentException e) {
            System.err.println("No se pudo crear el producto envasado (" 
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    @Override
    public ModalidadProducto getModalidad() {
        return ModalidadProducto.ENVASADO;
    }

    /**
     * Comprueba que la cantidad sea un número entero positivo.
     */
    @Override
    public boolean esCantidadValida(BigDecimal cantidad) {
        if (cantidad == null) {
            return false;
        }
        if (cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        BigDecimal cantidadSinCeros = cantidad.stripTrailingZeros();
        return cantidadSinCeros.scale() <= 0;
    }

    /**
     * Valida una cantidad de unidades completas.
     */
    @Override
    public void validarCantidad(BigDecimal cantidad) {
        try {
            Objects.requireNonNull(cantidad, "La cantidad es obligatoria");
            if (!esCantidadValida(cantidad)) {
                throw new IllegalArgumentException(
                        "La cantidad debe ser un número entero positivo de unidades");
            }
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("Cantidad no válida para el producto envasado ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve el formato del envase.
     */
    public String getFormatoEnvase() {
        return formatoEnvase;
    }
}
