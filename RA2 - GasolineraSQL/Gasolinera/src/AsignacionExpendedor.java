import java.time.LocalDate;
import java.util.Objects;

/**
 * Asignación de la función de expendedor con su acreditación para combustibles.
 */
public class AsignacionExpendedor extends AsignacionFuncion {
    private final String numeroAcreditacion;
    private final LocalDate fechaCaducidadAcreditacion;

    /**
     * Crea una asignación de expendedor con el número y caducidad de acreditación.
     */
    public AsignacionExpendedor(Empleado empleado, LocalDate fechaInicio,
                                String numeroAcreditacion,
                                LocalDate fechaCaducidadAcreditacion) {
        super(empleado, fechaInicio);
        try {
            if (numeroAcreditacion == null || numeroAcreditacion.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "El número de acreditación es obligatorio");
            }
            this.numeroAcreditacion = numeroAcreditacion.trim();
            this.fechaCaducidadAcreditacion = Objects.requireNonNull(
                    fechaCaducidadAcreditacion,
                    "La fecha de caducidad de la acreditación es obligatoria");
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo crear la asignación de expendedor ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve el identificador de esta función.
     */
    @Override
    public TipoFuncion getTipoFuncion() {
        return TipoFuncion.EXPENDEDOR;
    }

    /**
     * Devuelve el número de acreditación vigente durante este periodo.
     */
    public String getNumeroAcreditacion() {
        return numeroAcreditacion;
    }

    /**
     * Devuelve la fecha de caducidad de la acreditación.
     */
    public LocalDate getFechaCaducidadAcreditacion() {
        return fechaCaducidadAcreditacion;
    }
}
