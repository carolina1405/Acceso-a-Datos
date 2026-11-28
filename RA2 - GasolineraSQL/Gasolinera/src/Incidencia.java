import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Incidencia registrada en una estación, con un responsable actual opcional.
 *
 * La referencia identifica globalmente la incidencia. El responsable se
 * gestiona de forma independiente de la supervisión y las funciones del empleado.
 */
public class Incidencia {
    private static final Set<String> REFERENCIAS = new HashSet<>();

    private final String referencia;
    private final String descripcion;
    private final LocalDateTime fechaHoraApertura;
    private final Gasolinera estacion;
    private EstadoIncidencia estado;
    private Empleado responsable;

    /**
     * Crea una incidencia abierta que todavía no tiene responsable.
     */
    private Incidencia(String referencia, String descripcion,
                       LocalDateTime fechaHoraApertura, Gasolinera estacion) {
        if (referencia == null || referencia.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "La referencia de la incidencia es obligatoria");
        }
        if (descripcion == null || descripcion.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "La descripción de la incidencia es obligatoria");
        }
        this.referencia = referencia.trim();
        this.descripcion = descripcion.trim();
        this.fechaHoraApertura = Objects.requireNonNull(
                fechaHoraApertura,
                "La fecha y hora de apertura son obligatorias");
        this.estacion = Objects.requireNonNull(
                estacion, "La estación de la incidencia es obligatoria");
        this.estado = EstadoIncidencia.ABIERTA;
        this.responsable = null;
    }

    /**
     * Abre y registra una incidencia con referencia única en la aplicación.
     */
    public static Incidencia abrir(String referencia, String descripcion,
                                   LocalDateTime fechaHoraApertura,
                                   Gasolinera estacion) {
        try {
            if (referencia == null || referencia.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "La referencia de la incidencia es obligatoria");
            }
            String referenciaNormalizada = referencia.trim();
            synchronized (REFERENCIAS) {
                if (!REFERENCIAS.add(referenciaNormalizada)) {
                    throw new IllegalArgumentException(
                            "Ya existe una incidencia con esa referencia");
                }
            }

            try {
                Incidencia incidencia = new Incidencia(
                        referenciaNormalizada, descripcion,
                        fechaHoraApertura, estacion);
                estacion.registrarIncidencia(incidencia);
                return incidencia;
            } catch (IllegalArgumentException | IllegalStateException
                     | NullPointerException e) {
                synchronized (REFERENCIAS) {
                    REFERENCIAS.remove(referenciaNormalizada);
                }
                throw e;
            }
        } catch (IllegalArgumentException | IllegalStateException
                 | NullPointerException e) {
            System.err.println("No se pudo abrir la incidencia ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Cambia el estado actual de la incidencia.
     */
    public void cambiarEstado(EstadoIncidencia nuevoEstado) {
        try {
            this.estado = Objects.requireNonNull(
                    nuevoEstado, "El estado de la incidencia es obligatorio");
        } catch (NullPointerException e) {
            System.err.println("No se pudo cambiar el estado de la incidencia: "
                    + e.getMessage());
            throw e;
        }
    }

    /**
     * Asigna o cambia el empleado responsable, que debe pertenecer a la estación.
     */
    public synchronized void asignarResponsable(Empleado nuevoResponsable) {
        try {
            Objects.requireNonNull(
                    nuevoResponsable, "El empleado responsable es obligatorio");
            if (nuevoResponsable.getEstacion() != estacion) {
                throw new IllegalArgumentException(
                        "El empleado responsable debe estar adscrito a la estación de la incidencia");
            }
            if (responsable == nuevoResponsable) {
                return;
            }

            Empleado responsableAnterior = responsable;
            nuevoResponsable.registrarIncidenciaResponsable(this);
            responsable = nuevoResponsable;
            if (responsableAnterior != null) {
                responsableAnterior.retirarIncidenciaResponsable(this);
            }
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo asignar el responsable de la incidencia ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Deja la incidencia sin responsable actual.
     */
    public synchronized void desasignarResponsable() {
        if (responsable != null) {
            Empleado responsableAnterior = responsable;
            responsable = null;
            responsableAnterior.retirarIncidenciaResponsable(this);
        }
    }

    /**
     * Devuelve la referencia única de la incidencia.
     */
    public String getReferencia() {
        return referencia;
    }

    /**
     * Devuelve la descripción de la incidencia.
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Devuelve la fecha y hora de apertura.
     */
    public LocalDateTime getFechaHoraApertura() {
        return fechaHoraApertura;
    }

    /**
     * Devuelve el estado actual.
     */
    public EstadoIncidencia getEstado() {
        return estado;
    }

    /**
     * Devuelve la estación en la que se registró.
     */
    public Gasolinera getEstacion() {
        return estacion;
    }

    /**
     * Devuelve el responsable actual o null si todavía no está asignada.
     */
    public Empleado getResponsable() {
        return responsable;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Incidencia
                && referencia.equals(((Incidencia) objeto).referencia);
    }

    @Override
    public int hashCode() {
        return Objects.hash(referencia);
    }
}
