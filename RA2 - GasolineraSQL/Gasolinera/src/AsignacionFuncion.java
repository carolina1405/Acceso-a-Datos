import java.time.LocalDate;
import java.util.Objects;

/**
 * Periodo durante el que un empleado desempeña una función concreta.
 *
 * Se usa una clase abstracta para centralizar el estado y el cierre común de
 * todos los periodos. Cada subclase conserva las condiciones específicas de
 * su función. Las fechas y el empleado se fijan al crear la asignación; la
 * fecha de fin solo puede establecerse una vez a través de
 * Empleado.finalizarFuncion(...).
 */
public abstract class AsignacionFuncion {
    private final Empleado empleado;
    private final LocalDate fechaInicio;
    private LocalDate fechaFin;

    /**
     * Crea una asignación activa para un empleado desde la fecha indicada.
     */
    protected AsignacionFuncion(Empleado empleado, LocalDate fechaInicio) {
        try {
            this.empleado = Objects.requireNonNull(
                    empleado, "La asignación necesita un empleado");
            this.fechaInicio = Objects.requireNonNull(
                    fechaInicio, "La fecha de inicio es obligatoria");
            this.fechaFin = null;
        } catch (NullPointerException e) {
            System.err.println("No se pudo crear la asignación: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve el tipo de función de esta asignación.
     */
    public abstract TipoFuncion getTipoFuncion();

    /**
     * Devuelve el empleado al que pertenece esta asignación.
     */
    public Empleado getEmpleado() {
        return empleado;
    }

    /**
     * Devuelve la fecha de inicio del periodo.
     */
    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    /**
     * Devuelve la fecha de fin, o null si la asignación continúa activa.
     */
    public LocalDate getFechaFin() {
        return fechaFin;
    }

    /**
     * Cierra el periodo de la asignación. Solo puede invocarse desde el modelo
     * del empleado y una única vez.
     */
    void finalizar(LocalDate fechaFin) {
        try {
            Objects.requireNonNull(fechaFin, "La fecha de fin es obligatoria");
            if (this.fechaFin != null) {
                throw new IllegalStateException("La asignación ya está finalizada");
            }
            if (fechaFin.isBefore(this.fechaInicio)) {
                throw new IllegalArgumentException(
                        "La fecha de fin no puede ser anterior a la fecha de inicio");
            }
            this.fechaFin = fechaFin;
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException e) {
            System.err.println("No se pudo finalizar la asignación ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }
}
