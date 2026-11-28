import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Asignación de responsable de tienda con su presupuesto autorizado de compras.
 */
public class AsignacionResponsableTienda extends AsignacionFuncion {
    private final BigDecimal presupuestoCompras;

    /**
     * Crea una asignación de responsable con el presupuesto autorizado.
     */
    public AsignacionResponsableTienda(Empleado empleado, LocalDate fechaInicio,
                                       BigDecimal presupuestoCompras) {
        super(empleado, fechaInicio);
        try {
            this.presupuestoCompras = Objects.requireNonNull(
                    presupuestoCompras, "El presupuesto de compras es obligatorio");
            if (presupuestoCompras.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "El presupuesto de compras debe ser mayor que cero");
            }
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo crear la asignación de responsable de tienda ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve el identificador de esta función.
     */
    @Override
    public TipoFuncion getTipoFuncion() {
        return TipoFuncion.RESPONSABLE_TIENDA;
    }

    /**
     * Devuelve el presupuesto autorizado para compras durante este periodo.
     */
    public BigDecimal getPresupuestoCompras() {
        return presupuestoCompras;
    }
}
