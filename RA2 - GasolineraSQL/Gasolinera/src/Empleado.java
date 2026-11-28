import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Representa a una persona empleada por la empresa.
 *
 * El número interno y el documento de identidad identifican a la misma persona
 * aunque cambie de estación o de responsabilidades. La estación es una
 * adscripción actual y puede modificarse sin cambiar la identidad ni la
 * antigüedad del empleado.
 */
public class Empleado implements Comparable<Empleado> {
    //=========================================================
    //Atributos
    private final int numeroInterno;
    private final String documentoIdentidad;
    private final LocalDate fechaIncorporacion;

    private String nombre;
    private String telefono;
    private String email;
    private Gasolinera estacion;
    private Empleado supervisor;
    private final List<AsignacionFuncion> asignacionesFuncion = new ArrayList<>();
    private final List<Incidencia> incidenciasResponsable = new ArrayList<>();

    //=========================================================
    //Constructores
    /**
     * Crea un empleado adscrito a una estación y sin supervisor inicial.
     */
    public Empleado(int numeroInterno, String documentoIdentidad, String nombre,
                    String telefono, String email, LocalDate fechaIncorporacion,
                    Gasolinera estacion) {
        try {
            if (numeroInterno < 1) {
                throw new IllegalArgumentException("El número interno debe ser positivo");
            }
            if (documentoIdentidad == null || documentoIdentidad.trim().isEmpty()) {
                throw new IllegalArgumentException("El documento de identidad es obligatorio");
            }
            if (nombre == null || nombre.trim().isEmpty()) {
                throw new IllegalArgumentException("El nombre es obligatorio");
            }
            if (fechaIncorporacion == null) {
                throw new IllegalArgumentException("La fecha de incorporación es obligatoria");
            }
            this.numeroInterno = numeroInterno;
            this.documentoIdentidad = documentoIdentidad.trim();
            this.nombre = nombre.trim();
            this.telefono = telefono == null ? null : telefono.trim();
            this.email = email == null ? null : email.trim();
            this.fechaIncorporacion = fechaIncorporacion;
            this.estacion = Objects.requireNonNull(estacion, "El empleado necesita una estación");
            this.supervisor = null;
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo crear el empleado (" + e.getClass().getSimpleName()
                    + "): " + e.getMessage());
            throw e;
        }
    }

    //=========================================================
    //Adscripción y supervisión
    /**
     * Cambia únicamente la estación actual del empleado.
     */
    public synchronized void cambiarEstacion(Gasolinera nuevaEstacion) {
        try {
            Gasolinera estacionValidada = Objects.requireNonNull(nuevaEstacion,
                    "La nueva estación es obligatoria");
            if (!incidenciasResponsable.isEmpty()
                    && estacionValidada != estacion) {
                throw new IllegalStateException(
                        "Debe desasignar las incidencias antes de cambiar de estación");
            }
            this.estacion = estacionValidada;
        } catch (IllegalStateException | NullPointerException e) {
            System.err.println("No se pudo cambiar la estación del empleado ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Registra internamente una incidencia para la que este empleado es responsable.
     */
    synchronized void registrarIncidenciaResponsable(Incidencia incidencia) {
        try {
            Objects.requireNonNull(incidencia, "La incidencia es obligatoria");
            if (incidencia.getEstacion() != estacion) {
                throw new IllegalArgumentException(
                        "El empleado y la incidencia deben pertenecer a la misma estación");
            }
            if (!incidenciasResponsable.contains(incidencia)) {
                incidenciasResponsable.add(incidencia);
            }
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo registrar la incidencia del empleado ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Retira internamente la relación de responsabilidad de una incidencia.
     */
    synchronized void retirarIncidenciaResponsable(Incidencia incidencia) {
        incidenciasResponsable.remove(incidencia);
    }

    /**
     * Devuelve las incidencias de las que este empleado es responsable actualmente.
     */
    public synchronized List<Incidencia> getIncidenciasResponsable() {
        return Collections.unmodifiableList(
                new ArrayList<>(incidenciasResponsable));
    }

    /**
     * Establece el supervisor actual. No permite ciclos ni que un empleado
     * sea su propio supervisor.
     */
    public void cambiarSupervisor(Empleado nuevoSupervisor) {
        try {
            if (nuevoSupervisor == this) {
                throw new IllegalArgumentException("Un empleado no puede supervisarse a sí mismo");
            }
            if (nuevoSupervisor != null) {
                Empleado actual = nuevoSupervisor;
                while (actual != null) {
                    if (actual == this) {
                        throw new IllegalArgumentException(
                                "La supervisión produciría un ciclo");
                    }
                    actual = actual.supervisor;
                }
            }
            this.supervisor = nuevoSupervisor;
        } catch (IllegalArgumentException e) {
            System.err.println("No se pudo cambiar el supervisor (" + e.getClass().getSimpleName()
                    + "): " + e.getMessage());
            throw e;
        }
    }

    //=========================================================
    //Asignación de funciones
    /**
     * Añade un periodo de función al historial del empleado.
     *
     * No se permiten periodos solapados de la misma función; las funciones
     * diferentes pueden ejercerse simultáneamente.
     */
    public void asignarFuncion(AsignacionFuncion asignacion) {
        try {
            Objects.requireNonNull(asignacion, "La asignación es obligatoria");
            if (asignacion.getEmpleado() != this) {
                throw new IllegalArgumentException(
                        "La asignación debe pertenecer a este empleado");
            }
            if (asignacionesFuncion.contains(asignacion)) {
                throw new IllegalArgumentException(
                        "La asignación ya forma parte del historial del empleado");
            }
            boolean solapada = asignacionesFuncion.stream()
                    .anyMatch(existente -> periodosSeSolapan(
                            existente.getTipoFuncion(), existente.getFechaInicio(),
                            existente.getFechaFin(), asignacion.getTipoFuncion(),
                            asignacion.getFechaInicio(), asignacion.getFechaFin()));
            if (solapada) {
                throw new IllegalArgumentException(
                        "No se admiten periodos solapados de la misma función");
            }
            asignacionesFuncion.add(asignacion);
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo asignar la función ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Finaliza una asignación activa, conservando el periodo y sus condiciones
     * en el historial.
     */
    public void finalizarFuncion(AsignacionFuncion asignacion, LocalDate fechaFin) {
        try {
            Objects.requireNonNull(asignacion, "La asignación es obligatoria");
            Objects.requireNonNull(fechaFin, "La fecha de fin es obligatoria");
            if (!asignacionesFuncion.contains(asignacion)) {
                throw new IllegalArgumentException(
                        "La asignación no pertenece al historial del empleado");
            }
            if (asignacion.getFechaFin() != null) {
                throw new IllegalStateException("La asignación ya está finalizada");
            }
            if (fechaFin.isBefore(asignacion.getFechaInicio())) {
                throw new IllegalArgumentException(
                        "La fecha de fin no puede ser anterior a la fecha de inicio");
            }
            boolean solapada = asignacionesFuncion.stream()
                    .filter(existente -> existente != asignacion)
                    .anyMatch(existente -> periodosSeSolapan(
                            existente.getTipoFuncion(), existente.getFechaInicio(),
                            existente.getFechaFin(), asignacion.getTipoFuncion(),
                            asignacion.getFechaInicio(), fechaFin));
            if (solapada) {
                throw new IllegalArgumentException(
                        "El periodo finalizado se solaparía con otra asignación de la misma función");
            }
            asignacion.finalizar(fechaFin);
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException e) {
            System.err.println("No se pudo finalizar la función ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve una copia no modificable del historial de funciones.
     */
    public List<AsignacionFuncion> getAsignacionesFuncion() {
        return Collections.unmodifiableList(new ArrayList<>(asignacionesFuncion));
    }

    /**
     * Comprueba si dos periodos inclusivos se solapan y corresponden a la misma función.
     */
    private boolean periodosSeSolapan(TipoFuncion tipoPrimero, LocalDate inicioPrimero,
                                      LocalDate finPrimero, TipoFuncion tipoSegundo,
                                      LocalDate inicioSegundo, LocalDate finSegundo) {
        if (tipoPrimero != tipoSegundo) {
            return false;
        }
        boolean primeroTerminaAntes = finPrimero != null && finPrimero.isBefore(inicioSegundo);
        boolean segundoTerminaAntes = finSegundo != null && finSegundo.isBefore(inicioPrimero);
        return !primeroTerminaAntes && !segundoTerminaAntes;
    }

    //=========================================================
    //Ordenación e identidad
    /**
     * Ordena los empleados por número interno ascendente.
     */
    @Override
    public int compareTo(Empleado otro) {
        return Integer.compare(numeroInterno, otro.numeroInterno);
    }

    /**
     * Dos empleados son iguales si tienen el mismo número interno.
     */
    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Empleado
                && numeroInterno == ((Empleado) objeto).numeroInterno;
    }

    @Override
    public int hashCode() {
        return Objects.hash(numeroInterno);
    }

    //=========================================================
    //Getters y setters
    public int getNumeroInterno() {
        return numeroInterno;
    }

    public String getDocumentoIdentidad() {
        return documentoIdentidad;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        this.nombre = nombre.trim();
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono == null ? null : telefono.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? null : email.trim();
    }

    public LocalDate getFechaIncorporacion() {
        return fechaIncorporacion;
    }

    public Gasolinera getEstacion() {
        return estacion;
    }

    public Empleado getSupervisor() {
        return supervisor;
    }

    //=========================================================
    //Representación
    @Override
    public String toString() {
        return numeroInterno
                + "\t" + documentoIdentidad
                + "\t" + nombre
                + "\t" + telefono
                + "\t" + email
                + "\t" + fechaIncorporacion
                + "\t" + estacion.getCodigoInterno();
    }
}
