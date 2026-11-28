import java.time.LocalDate;

/**
 * Asignación de jefe de estación con su nivel de autorización excepcional.
 */
public class AsignacionJefeEstacion extends AsignacionFuncion {
    private final int nivelAutorizacion;

    /**
     * Crea una asignación de jefe con el nivel de autorización indicado.
     */
    public AsignacionJefeEstacion(Empleado empleado, LocalDate fechaInicio,
                                  int nivelAutorizacion) {
        super(empleado, fechaInicio);
        try {
            if (nivelAutorizacion < 1) {
                throw new IllegalArgumentException(
                        "El nivel de autorización debe ser positivo");
            }
            this.nivelAutorizacion = nivelAutorizacion;
        } catch (IllegalArgumentException e) {
            System.err.println("No se pudo crear la asignación de jefe de estación: "
                    + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve el identificador de esta función.
     */
    @Override
    public TipoFuncion getTipoFuncion() {
        return TipoFuncion.JEFE_ESTACION;
    }

    /**
     * Devuelve el nivel de autorización para operaciones excepcionales.
     */
    public int getNivelAutorizacion() {
        return nivelAutorizacion;
    }
}
