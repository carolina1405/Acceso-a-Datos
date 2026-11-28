import java.time.LocalDate;
import java.util.Objects;

/**
 * Tarjeta de fidelización que puede registrarse sin titular y asignarse a un
 * único cliente.
 *
 * El número es una referencia de negocio única; en una base de datos no
 * sustituye al identificador técnico de la tarjeta.
 */
public class TarjetaFidelizacion {
    private final String numero;
    private final LocalDate fechaEmision;
    private Cliente cliente;
    private LocalDate fechaAsignacion;

    /**
     * Registra una tarjeta emitida que todavía no tiene titular.
     */
    public TarjetaFidelizacion(String numero, LocalDate fechaEmision) {
        try {
            if (numero == null || numero.trim().isEmpty()) {
                throw new IllegalArgumentException("El número de tarjeta es obligatorio");
            }
            this.fechaEmision = Objects.requireNonNull(
                    fechaEmision, "La fecha de emisión es obligatoria");
            this.numero = numero.trim();
            this.cliente = null;
            this.fechaAsignacion = null;
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo registrar la tarjeta ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Asigna esta tarjeta a un cliente y registra la fecha de entrega.
     */
    public void asignarA(Cliente cliente, LocalDate fechaAsignacion) {
        try {
            Objects.requireNonNull(cliente, "El cliente es obligatorio");
            Objects.requireNonNull(fechaAsignacion, "La fecha de asignación es obligatoria");
            if (this.cliente != null) {
                throw new IllegalStateException("La tarjeta ya está asignada a un cliente");
            }
            if (cliente.getTarjeta() != null) {
                throw new IllegalStateException("El cliente ya tiene una tarjeta asignada");
            }
            if (fechaAsignacion.isBefore(fechaEmision)) {
                throw new IllegalArgumentException(
                        "La fecha de asignación no puede ser anterior a la emisión");
            }

            cliente.registrarTarjeta(this);
            this.cliente = cliente;
            this.fechaAsignacion = fechaAsignacion;
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException e) {
            System.err.println("No se pudo asignar la tarjeta ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    public String getNumero() {
        return numero;
    }

    public LocalDate getFechaEmision() {
        return fechaEmision;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public LocalDate getFechaAsignacion() {
        return fechaAsignacion;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof TarjetaFidelizacion
                && numero.equals(((TarjetaFidelizacion) objeto).numero);
    }

    @Override
    public int hashCode() {
        return Objects.hash(numero);
    }

    @Override
    public String toString() {
        return numero + "\t" + fechaEmision + "\t"
                + (cliente == null ? "Sin asignar" : cliente.getCodigoCliente())
                + "\t" + fechaAsignacion;
    }
}
