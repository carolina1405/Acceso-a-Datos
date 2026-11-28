import java.time.LocalDate;
import java.util.Objects;

/**
 * Inscripción de un cliente registrado en una campaña promocional.
 *
 * Conserva la fecha en que se produjo la inscripción y relaciona exactamente
 * una campaña con un cliente. No necesita que el cliente tenga tarjeta.
 */
public class InscripcionCampania {
    private final CampaniaPromocional campania;
    private final Cliente cliente;
    private final LocalDate fechaInscripcion;

    /**
     * Crea una inscripción válida para una campaña y un cliente registrados.
     */
    InscripcionCampania(CampaniaPromocional campania, Cliente cliente,
                        LocalDate fechaInscripcion) {
        try {
            this.campania = Objects.requireNonNull(
                    campania, "La campaña promocional es obligatoria");
            this.cliente = Objects.requireNonNull(
                    cliente, "El cliente inscrito es obligatorio");
            this.fechaInscripcion = Objects.requireNonNull(
                    fechaInscripcion, "La fecha de inscripción es obligatoria");
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo crear la inscripción a la campaña ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve la campaña promocional.
     */
    public CampaniaPromocional getCampania() {
        return campania;
    }

    /**
     * Devuelve el cliente inscrito.
     */
    public Cliente getCliente() {
        return cliente;
    }

    /**
     * Devuelve la fecha de inscripción.
     */
    public LocalDate getFechaInscripcion() {
        return fechaInscripcion;
    }
}
