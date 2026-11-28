import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Campaña promocional con un periodo determinado y una lista de inscritos.
 *
 * La campaña puede existir sin clientes inscritos. Un cliente puede participar
 * en varias campañas y solo puede inscribirse una vez en la misma campaña.
 */
public class CampaniaPromocional {
    private final String codigo;
    private String nombre;
    private String descripcion;
    private final LocalDate fechaInicio;
    private final LocalDate fechaFin;
    private final Map<Cliente, InscripcionCampania> inscripciones;

    /**
     * Crea una campaña promocional sin inscritos.
     */
    public CampaniaPromocional(String codigo, String nombre, String descripcion,
                               LocalDate fechaInicio, LocalDate fechaFin) {
        try {
            if (codigo == null || codigo.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "El código de la campaña es obligatorio");
            }
            if (nombre == null || nombre.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "El nombre de la campaña es obligatorio");
            }
            if (descripcion == null || descripcion.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "La descripción de la campaña es obligatoria");
            }

            this.codigo = codigo.trim();
            this.nombre = nombre.trim();
            this.descripcion = descripcion.trim();
            this.fechaInicio = Objects.requireNonNull(
                    fechaInicio, "La fecha de inicio es obligatoria");
            this.fechaFin = Objects.requireNonNull(
                    fechaFin, "La fecha de fin es obligatoria");

            if (fechaFin.isBefore(fechaInicio)) {
                throw new IllegalArgumentException(
                        "La fecha de fin no puede ser anterior a la fecha de inicio");
            }
            this.inscripciones = new LinkedHashMap<>();
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo crear la campaña promocional ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Inscribe a un cliente registrado una única vez en la campaña.
     */
    public InscripcionCampania inscribirCliente(Cliente cliente,
                                                LocalDate fechaInscripcion) {
        try {
            Objects.requireNonNull(cliente, "El cliente es obligatorio");
            if (inscripciones.containsKey(cliente)) {
                throw new IllegalArgumentException(
                        "El cliente ya está inscrito en esta campaña");
            }

            InscripcionCampania inscripcion =
                    new InscripcionCampania(this, cliente, fechaInscripcion);
            inscripciones.put(cliente, inscripcion);
            cliente.registrarInscripcion(inscripcion);
            return inscripcion;
        } catch (IllegalArgumentException | NullPointerException
                 | IllegalStateException e) {
            System.err.println("No se pudo inscribir al cliente ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve el código único de la campaña.
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Devuelve el nombre de la campaña.
     */
    public String getNombre() {
        return nombre;
    }

    /**
     * Modifica el nombre de la campaña.
     */
    public void setNombre(String nombre) {
        try {
            if (nombre == null || nombre.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "El nombre de la campaña es obligatorio");
            }
            this.nombre = nombre.trim();
        } catch (IllegalArgumentException e) {
            System.err.println("No se pudo modificar el nombre de la campaña ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve la descripción de la campaña.
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Modifica la descripción de la campaña.
     */
    public void setDescripcion(String descripcion) {
        try {
            if (descripcion == null || descripcion.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "La descripción de la campaña es obligatoria");
            }
            this.descripcion = descripcion.trim();
        } catch (IllegalArgumentException e) {
            System.err.println("No se pudo modificar la descripción de la campaña ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve la fecha de inicio.
     */
    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    /**
     * Devuelve la fecha de fin.
     */
    public LocalDate getFechaFin() {
        return fechaFin;
    }

    /**
     * Indica si el cliente ya está inscrito en la campaña.
     */
    public boolean contieneCliente(Cliente cliente) {
        return cliente != null && inscripciones.containsKey(cliente);
    }

    /**
     * Devuelve una vista de solo lectura de las inscripciones.
     */
    public Collection<InscripcionCampania> getInscripciones() {
        return Collections.unmodifiableCollection(inscripciones.values());
    }

    /**
     * Devuelve el número de clientes inscritos.
     */
    public int getNumeroInscritos() {
        return inscripciones.size();
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof CampaniaPromocional
                && codigo.equals(((CampaniaPromocional) objeto).codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    @Override
    public String toString() {
        return codigo + "\t" + nombre + "\t" + fechaInicio + "\t" + fechaFin;
    }
}
