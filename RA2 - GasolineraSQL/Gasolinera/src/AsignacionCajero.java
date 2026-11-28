import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Asignación de la función de cajero con su límite de devoluciones autorizado.
 */
public class AsignacionCajero extends AsignacionFuncion {
    private final BigDecimal limiteDevoluciones;

    /**
     * Crea una asignación de cajero con el límite autorizado para devoluciones.
     */
    public AsignacionCajero(Empleado empleado, LocalDate fechaInicio,
                            BigDecimal limiteDevoluciones) {
        super(empleado, fechaInicio);
        try {
            this.limiteDevoluciones = Objects.requireNonNull(
                    limiteDevoluciones, "El límite de devoluciones es obligatorio");
            if (limiteDevoluciones.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "El límite de devoluciones debe ser mayor que cero");
            }
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo crear la asignación de cajero ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve el identificador de esta función.
     */
    @Override
    public TipoFuncion getTipoFuncion() {
        return TipoFuncion.CAJERO;
    }

    /**
     * Devuelve el límite autorizado para devoluciones durante este periodo.
     */
    public BigDecimal getLimiteDevoluciones() {
        return limiteDevoluciones;
    }
}
