import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Empresa registrada como suministradora de productos.
 *
 * El proveedor solo puede existir en el catálogo si ya tiene al menos un
 * acuerdo vigente. Sus acuerdos se mantienen en ambos extremos de la relación
 * para permitir consultar tanto los productos suministrados como sus proveedores.
 */
public class Proveedor {
    private final int codigoInterno;
    private final String identificacionFiscal;
    private final String razonSocial;
    private final String telefono;
    private final String email;
    private final Map<Producto, AcuerdoSuministro> acuerdos;

    /**
     * Constructor privado: obliga a crear el proveedor junto con su primer acuerdo.
     */
    private Proveedor(int codigoInterno, String identificacionFiscal,
                      String razonSocial, String telefono, String email) {
        try {
            if (codigoInterno < 1) {
                throw new IllegalArgumentException(
                        "El código interno debe ser positivo");
            }
            if (identificacionFiscal == null
                    || identificacionFiscal.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "La identificación fiscal es obligatoria");
            }
            if (razonSocial == null || razonSocial.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "La razón social es obligatoria");
            }

            String telefonoNormalizado = normalizarOpcional(telefono);
            String emailNormalizado = normalizarOpcional(email);
            if (telefonoNormalizado == null && emailNormalizado == null) {
                throw new IllegalArgumentException(
                        "Debe facilitarse al menos un dato de contacto");
            }

            this.codigoInterno = codigoInterno;
            this.identificacionFiscal = identificacionFiscal.trim();
            this.razonSocial = razonSocial.trim();
            this.telefono = telefonoNormalizado;
            this.email = emailNormalizado;
            this.acuerdos = new LinkedHashMap<>();
        } catch (IllegalArgumentException e) {
            System.err.println("No se pudo crear el proveedor ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Normaliza datos de contacto opcionales.
     */
    private String normalizarOpcional(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        return valor.trim();
    }

    /**
     * Crea un proveedor junto con su acuerdo inicial y confirma ambos extremos
     * de forma conjunta.
     */
    public static Proveedor crearConPrimerAcuerdo(
            int codigoInterno, String identificacionFiscal, String razonSocial,
            String telefono, String email, Producto producto,
            String referenciaProveedor, BigDecimal precioCompra,
            int plazoEntregaDias) {
        try {
            Objects.requireNonNull(producto, "El producto inicial es obligatorio");
            Proveedor proveedor = new Proveedor(
                    codigoInterno, identificacionFiscal, razonSocial,
                    telefono, email);
            proveedor.agregarAcuerdo(
                    producto, referenciaProveedor,
                    precioCompra, plazoEntregaDias);
            return proveedor;
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo confirmar el proveedor con su acuerdo ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Añade un acuerdo vigente. Un proveedor y un producto solo pueden tener
     * una relación de suministro activa.
     */
    public void agregarAcuerdo(Producto producto,
                               String referenciaProveedor,
                               BigDecimal precioCompra,
                               int plazoEntregaDias) {
        try {
            Objects.requireNonNull(producto, "El producto es obligatorio");
            if (acuerdos.containsKey(producto)
                    || producto.tieneAcuerdoCon(this)) {
                throw new IllegalArgumentException(
                        "Ya existe un acuerdo vigente entre el proveedor y el producto");
            }

            AcuerdoSuministro acuerdo = new AcuerdoSuministro(
                    this, producto, referenciaProveedor,
                    precioCompra, plazoEntregaDias);
            acuerdos.put(producto, acuerdo);
            producto.registrarAcuerdo(acuerdo);
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo añadir el acuerdo de suministro ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Elimina un acuerdo, impidiendo dejar aislado al proveedor o al producto.
     */
    public void eliminarAcuerdo(Producto producto) {
        try {
            Objects.requireNonNull(producto, "El producto es obligatorio");
            AcuerdoSuministro acuerdo = acuerdos.get(producto);
            if (acuerdo == null) {
                throw new IllegalArgumentException(
                        "No existe un acuerdo con el producto indicado");
            }
            if (acuerdos.size() == 1) {
                throw new IllegalStateException(
                        "No se puede eliminar el último acuerdo del proveedor");
            }
            if (producto.getAcuerdos().size() == 1) {
                throw new IllegalStateException(
                        "No se puede eliminar el último acuerdo del producto");
            }

            acuerdos.remove(producto);
            producto.eliminarAcuerdoInterno(this);
        } catch (IllegalArgumentException | IllegalStateException
                 | NullPointerException e) {
            System.err.println("No se pudo eliminar el acuerdo de suministro ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Registra internamente un acuerdo creado desde el producto.
     */
    void registrarAcuerdo(AcuerdoSuministro acuerdo) {
        try {
            Objects.requireNonNull(acuerdo, "El acuerdo es obligatorio");
            Producto producto = Objects.requireNonNull(
                    acuerdo.getProducto(), "El producto del acuerdo es obligatorio");
            if (acuerdos.containsKey(producto)) {
                throw new IllegalArgumentException(
                        "Ya existe un acuerdo con este producto");
            }
            acuerdos.put(producto, acuerdo);
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo registrar el acuerdo (" 
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Devuelve el código interno del proveedor.
     */
    public int getCodigoInterno() {
        return codigoInterno;
    }

    /**
     * Devuelve la identificación fiscal.
     */
    public String getIdentificacionFiscal() {
        return identificacionFiscal;
    }

    /**
     * Devuelve la razón social.
     */
    public String getRazonSocial() {
        return razonSocial;
    }

    /**
     * Devuelve el teléfono, o null si no se informó.
     */
    public String getTelefono() {
        return telefono;
    }

    /**
     * Devuelve el correo electrónico, o null si no se informó.
     */
    public String getEmail() {
        return email;
    }

    /**
     * Devuelve una vista de solo lectura de los acuerdos del proveedor.
     */
    public Collection<AcuerdoSuministro> getAcuerdos() {
        return Collections.unmodifiableCollection(acuerdos.values());
    }

    /**
     * Indica si el proveedor mantiene un acuerdo con el producto.
     */
    public boolean suministra(Producto producto) {
        return producto != null && acuerdos.containsKey(producto);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Proveedor
                && codigoInterno == ((Proveedor) objeto).codigoInterno;
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigoInterno);
    }

    @Override
    public String toString() {
        return codigoInterno + "\t" + identificacionFiscal + "\t" + razonSocial;
    }
}
