import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.HashSet;
import java.util.Set;

/**
 * Venta registrada de tienda realizada en una estación por un empleado.
 *
 * Una venta comienza registrada solamente cuando contiene al menos una línea.
 * Puede asociarse a un cliente, admitir una compra anónima y acumular cobros
 * parciales hasta alcanzar exactamente su importe total.
 */
public class VentaTienda {
    private static final Set<String> REFERENCIAS_TICKET =
            new HashSet<>();

    private final String referenciaTicket;
    private final Gasolinera estacion;
    private final Empleado empleado;
    private final Cliente cliente;
    private final LocalDateTime fechaHora;
    private final Map<Integer, LineaVentaTienda> lineas;
    private final List<CobroTienda> cobros;
    private EstadoCobroVenta estadoCobro;

    /**
     * Crea una venta registrada con líneas iniciales.
     */
    private VentaTienda(String referenciaTicket, Gasolinera estacion,
                        Empleado empleado, Cliente cliente,
                        LocalDateTime fechaHora,
                        Collection<LineaVentaTienda> lineasIniciales) {
        try {
            if (referenciaTicket == null
                    || referenciaTicket.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "La referencia del ticket es obligatoria");
            }
            this.referenciaTicket = referenciaTicket.trim();
            this.estacion = Objects.requireNonNull(
                    estacion, "La estación es obligatoria");
            this.empleado = Objects.requireNonNull(
                    empleado, "El empleado registrador es obligatorio");
            if (empleado.getEstacion() != estacion) {
                throw new IllegalArgumentException(
                        "El empleado debe estar adscrito a la estación de la venta");
            }
            this.cliente = cliente;
            this.fechaHora = Objects.requireNonNull(
                    fechaHora, "La fecha y hora de la venta son obligatorias");
            this.lineas = new LinkedHashMap<>();
            this.cobros = new ArrayList<>();
            this.estadoCobro = EstadoCobroVenta.PENDIENTE;

            registrarLineasIniciales(lineasIniciales);
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo registrar la venta de tienda ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Registra una venta con al menos una línea.
     */
    public static VentaTienda registrar(String referenciaTicket,
                                        Gasolinera estacion,
                                        Empleado empleado,
                                        Cliente cliente,
                                        LocalDateTime fechaHora,
                                        Collection<LineaVentaTienda> lineas) {
        try {
            if (referenciaTicket == null
                    || referenciaTicket.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "La referencia del ticket es obligatoria");
            }
            String referenciaNormalizada = referenciaTicket.trim();
            synchronized (REFERENCIAS_TICKET) {
                if (REFERENCIAS_TICKET.contains(referenciaNormalizada)) {
                    throw new IllegalArgumentException(
                            "Ya existe una venta con esa referencia de ticket");
                }
                REFERENCIAS_TICKET.add(referenciaNormalizada);
            }
            try {
                return new VentaTienda(
                        referenciaNormalizada, estacion, empleado,
                        cliente, fechaHora, lineas);
            } catch (RuntimeException e) {
                synchronized (REFERENCIAS_TICKET) {
                    REFERENCIAS_TICKET.remove(referenciaNormalizada);
                }
                throw e;
            }
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo registrar la venta de tienda ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Registra una compra anónima con al menos una línea.
     */
    public static VentaTienda registrarAnonima(
            String referenciaTicket, Gasolinera estacion,
            Empleado empleado, LocalDateTime fechaHora,
            Collection<LineaVentaTienda> lineas) {
        return registrar(
                referenciaTicket, estacion, empleado, null,
                fechaHora, lineas);
    }

    /**
     * Valida y registra las líneas iniciales.
     */
    private void registrarLineasIniciales(
            Collection<LineaVentaTienda> lineasIniciales) {
        try {
            Objects.requireNonNull(
                    lineasIniciales, "Las líneas de la venta son obligatorias");
            if (lineasIniciales.isEmpty()) {
                throw new IllegalArgumentException(
                        "Una venta registrada debe tener al menos una línea");
            }

            Set<Integer> numerosOrden = new HashSet<>();
            for (LineaVentaTienda linea : lineasIniciales) {
                Objects.requireNonNull(linea, "La línea es obligatoria");
                if (!numerosOrden.add(linea.getNumeroOrden())) {
                    throw new IllegalArgumentException(
                            "El número de orden ya existe dentro del ticket");
                }
                if (linea.getVenta() != null && linea.getVenta() != this) {
                    throw new IllegalArgumentException(
                            "La línea ya pertenece a otra venta");
                }
            }
            lineasIniciales.forEach(this::registrarLineaSinDuplicar);
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("No se pudo registrar las líneas de la venta ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Valida internamente la pertenencia y el número de orden de una línea.
     */
    private void registrarLineaSinDuplicar(LineaVentaTienda linea) {
        Objects.requireNonNull(linea, "La línea es obligatoria");
        if (lineas.containsKey(linea.getNumeroOrden())) {
            throw new IllegalArgumentException(
                    "El número de orden ya existe dentro del ticket");
        }
        if (linea.getVenta() != null && linea.getVenta() != this) {
            throw new IllegalArgumentException(
                    "La línea ya pertenece a otra venta");
        }
        linea.asignarAVenta(this);
        lineas.put(linea.getNumeroOrden(), linea);
    }

    /**
     * Registra un cobro y actualiza el estado según el importe acumulado.
     */
    public CobroTienda agregarCobro(BigDecimal importe,
                                    LocalDateTime fechaHora,
                                    MedioPago medioPago) {
        try {
            if (estadoCobro == EstadoCobroVenta.PAGADA) {
                throw new IllegalStateException(
                        "La venta ya está completamente pagada");
            }

            CobroTienda cobro =
                    new CobroTienda(this, importe, fechaHora, medioPago);
            BigDecimal importeCobrado = getImporteCobrado()
                    .add(cobro.getImporte());

            if (importeCobrado.compareTo(getImporteTotal()) > 0) {
                throw new IllegalArgumentException(
                        "Los cobros no pueden superar el importe total de la venta");
            }

            cobros.add(cobro);
            actualizarEstadoCobro();
            return cobro;
        } catch (IllegalArgumentException | IllegalStateException
                 | NullPointerException e) {
            System.err.println("No se pudo registrar el cobro de la venta ("
                    + e.getClass().getSimpleName() + "): " + e.getMessage());
            throw e;
        }
    }

    /**
     * Actualiza el estado mediante la suma real de los cobros registrados.
     */
    private void actualizarEstadoCobro() {
        BigDecimal importeCobrado = getImporteCobrado();
        if (importeCobrado.compareTo(BigDecimal.ZERO) == 0) {
            estadoCobro = EstadoCobroVenta.PENDIENTE;
        } else if (importeCobrado.compareTo(getImporteTotal()) < 0) {
            estadoCobro = EstadoCobroVenta.PARCIAL;
        } else {
            estadoCobro = EstadoCobroVenta.PAGADA;
        }
    }

    /**
     * Devuelve la referencia única del ticket.
     */
    public String getReferenciaTicket() {
        return referenciaTicket;
    }

    /**
     * Devuelve la estación de la venta.
     */
    public Gasolinera getEstacion() {
        return estacion;
    }

    /**
     * Devuelve el empleado que registró la venta.
     */
    public Empleado getEmpleado() {
        return empleado;
    }

    /**
     * Devuelve el cliente asociado, o null para una compra anónima.
     */
    public Cliente getCliente() {
        return cliente;
    }

    /**
     * Devuelve la fecha y hora de la venta.
     */
    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    /**
     * Devuelve una vista de solo lectura de las líneas.
     */
    public Collection<LineaVentaTienda> getLineas() {
        return Collections.unmodifiableCollection(lineas.values());
    }

    /**
     * Devuelve una vista de solo lectura de los cobros.
     */
    public Collection<CobroTienda> getCobros() {
        return Collections.unmodifiableList(cobros);
    }

    /**
     * Devuelve las devoluciones registradas para las líneas de este ticket.
     */
    public List<Devolucion> getDevoluciones() {
        return lineas.values().stream()
                .flatMap(linea -> linea.getDevoluciones().stream())
                .toList();
    }

    /**
     * Devuelve el estado actual de cobro.
     */
    public EstadoCobroVenta getEstadoCobro() {
        return estadoCobro;
    }

    /**
     * Suma los importes registrados en las líneas.
     */
    public BigDecimal getImporteTotal() {
        return lineas.values().stream()
                .map(LineaVentaTienda::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(Producto.ESCALA_MONETARIA,
                        Producto.REDONDEO_MONETARIO);
    }

    /**
     * Suma los importes de los cobros registrados.
     */
    public BigDecimal getImporteCobrado() {
        return cobros.stream()
                .map(CobroTienda::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(Producto.ESCALA_MONETARIA,
                        Producto.REDONDEO_MONETARIO);
    }

    /**
     * Devuelve el saldo pendiente de cobro.
     */
    public BigDecimal getSaldoPendiente() {
        return getImporteTotal()
                .subtract(getImporteCobrado())
                .setScale(Producto.ESCALA_MONETARIA,
                        Producto.REDONDEO_MONETARIO);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof VentaTienda
                && referenciaTicket.equals(
                        ((VentaTienda) objeto).referenciaTicket);
    }

    @Override
    public int hashCode() {
        return Objects.hash(referenciaTicket);
    }
}
