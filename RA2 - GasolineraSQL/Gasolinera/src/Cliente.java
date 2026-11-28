import java.util.Objects;

/**
 * Cliente registrado de la empresa.
 *
 * El código identifica al cliente en el negocio; una base de datos debe usar
 * además un identificador técnico independiente. El teléfono y el correo son
 * medios de contacto opcionales, pero debe facilitarse al menos uno. La
 * matrícula se conserva por compatibilidad con la gestión de repostajes y
 * también puede faltar.
 */
public class Cliente implements Comparable<Cliente> {
    private final int codigoCliente;
    private String nombre;
    private String telefono;
    private String email;
    private String matricula;
    private TarjetaFidelizacion tarjeta;

    /**
     * Crea un cliente usando el formato anterior, sin correo electrónico.
     */
    public Cliente(int codigoCliente, String nombre, String telefono, String matricula) {
        this(codigoCliente, nombre, telefono, null, matricula);
    }

    /**
     * Crea un cliente registrado.
     *
     * Se requiere al menos un medio de contacto entre teléfono y correo;
     * el otro medio y la matrícula pueden faltar.
     */
    public Cliente(int codigoCliente, String nombre, String telefono,
                   String email, String matricula) {
        try {
            if (codigoCliente < 1) {
                throw new IllegalArgumentException("El código del cliente debe ser positivo");
            }
            if (nombre == null || nombre.trim().isEmpty()) {
                throw new IllegalArgumentException("El nombre es obligatorio");
            }
            String telefonoNormalizado = normalizarOpcional(telefono);
            String emailNormalizado = normalizarOpcional(email);
            if (telefonoNormalizado == null && emailNormalizado == null) {
                throw new IllegalArgumentException(
                        "Debe facilitarse un teléfono o un correo electrónico");
            }
            this.codigoCliente = codigoCliente;
            this.nombre = nombre.trim();
            this.telefono = telefonoNormalizado;
            this.email = emailNormalizado;
            this.matricula = normalizarOpcional(matricula);
            this.tarjeta = null;
        } catch (IllegalArgumentException e) {
            System.err.println("No se pudo crear el cliente: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Normaliza un dato opcional, convirtiendo los valores vacíos en null.
     */
    private String normalizarOpcional(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        return valor.trim();
    }

    /**
     * Asigna una tarjeta al cliente. La tarjeta valida y actualiza ambos lados
     * de la relación para conservar la cardinalidad 1:1.
     */
    public void asignarTarjeta(TarjetaFidelizacion tarjeta,
                               java.time.LocalDate fechaAsignacion) {
        try {
            Objects.requireNonNull(tarjeta, "La tarjeta es obligatoria");
            tarjeta.asignarA(this, fechaAsignacion);
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException e) {
            System.err.println("No se pudo asignar la tarjeta ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Registra internamente la tarjeta después de validar la asignación.
     */
    void registrarTarjeta(TarjetaFidelizacion tarjeta) {
        if (this.tarjeta != null) {
            throw new IllegalStateException("El cliente ya tiene una tarjeta asignada");
        }
        this.tarjeta = tarjeta;
    }

    /**
     * Ordena los clientes por nombre y después por código ascendente.
     */
    @Override
    public int compareTo(Cliente otro) {
        int resultado = nombre.compareToIgnoreCase(otro.nombre);
        return resultado != 0 ? resultado : Integer.compare(codigoCliente, otro.codigoCliente);
    }

    /**
     * Dos clientes son iguales si tienen el mismo código de negocio.
     */
    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Cliente
                && codigoCliente == ((Cliente) objeto).codigoCliente;
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigoCliente);
    }

    public int getID() {
        return codigoCliente;
    }

    public int getCodigoCliente() {
        return codigoCliente;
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
        String telefonoNormalizado = normalizarOpcional(telefono);
        if (telefonoNormalizado == null && email == null) {
            throw new IllegalArgumentException(
                    "Debe mantenerse al menos un medio de contacto");
        }
        this.telefono = telefonoNormalizado;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        String emailNormalizado = normalizarOpcional(email);
        if (emailNormalizado == null && telefono == null) {
            throw new IllegalArgumentException(
                    "Debe mantenerse al menos un medio de contacto");
        }
        this.email = emailNormalizado;
    }

    public String getMatricula() {
        return matricula;
    }

    public void setMatricula(String matricula) {
        this.matricula = normalizarOpcional(matricula);
    }

    public TarjetaFidelizacion getTarjeta() {
        return tarjeta;
    }

    @Override
    public String toString() {
        return codigoCliente
                + "\t" + nombre
                + "\t" + telefono
                + "\t" + matricula;
    }
}
