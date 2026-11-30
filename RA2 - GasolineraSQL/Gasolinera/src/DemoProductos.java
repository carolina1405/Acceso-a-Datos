import java.math.BigDecimal;

/**
 * Demostración de la validación de cantidades y del cálculo de importes con
 * productos de las dos modalidades de venta.
 *
 * <p>La demostración no guarda ni lee datos de MySQL. Crea un producto
 * envasado y otro a granel, prepara líneas de ticket con ambos y muestra que
 * cada modalidad aplica sus propias reglas. También comprueba que un cambio
 * posterior del precio del catálogo no altera el precio ya aplicado en una
 * línea.</p>
 */
public class DemoProductos {

    /**
     * Ejecuta la demostración.
     *
     * @param args argumentos de línea de comandos; no se utilizan.
     */
    public static void main(String[] args) {
        try {
            ProductoEnvasado agua = new ProductoEnvasado(
                    "ENV-AGUA-500",
                    "Agua mineral 500 ml",
                    new BigDecimal("1.20"),
                    "Botella 500 ml");

            ProductoGranel nueces = new ProductoGranel(
                    "GRAN-NUECES-1",
                    "Nueces a granel",
                    new BigDecimal("12.50"),
                    3);

            LineaVentaTienda lineaEnvasada = new LineaVentaTienda(
                    1, agua, new BigDecimal("3"));
            LineaVentaTienda lineaGranel = new LineaVentaTienda(
                    2, nueces, new BigDecimal("0.500"));

            mostrarLinea(lineaEnvasada);
            mostrarLinea(lineaGranel);

            probarCantidadInvalida(agua, new BigDecimal("1.5"),
                    "producto envasado con cantidad decimal");
            probarCantidadInvalida(nueces, new BigDecimal("0.1234"),
                    "producto a granel con más decimales que su precisión");

            BigDecimal importeAntesDelCambio = lineaEnvasada.getImporte();
            agua.setPrecioVentaVigente(new BigDecimal("1.50"));

            System.out.println();
            System.out.println("Cambio del precio de catálogo de ENV-AGUA-500 a "
                    + agua.getPrecioVentaVigente());
            System.out.println("Importe de la línea antes del cambio: "
                    + importeAntesDelCambio);
            System.out.println("Importe de la línea después del cambio: "
                    + lineaEnvasada.getImporte());
            System.out.println("El precio aplicado en la línea sigue siendo: "
                    + lineaEnvasada.getPrecioUnitarioAplicado());
        } catch (IllegalArgumentException e) {
            System.err.println("ERROR de validación en la demostración: "
                    + e.getMessage());
        } catch (NullPointerException e) {
            System.err.println("ERROR de datos obligatorios en la demostración: "
                    + e.getMessage());
        }
    }

    /**
     * Muestra la modalidad, la cantidad, el precio aplicado y el importe de
     * una línea.
     *
     * @param linea línea que se desea mostrar.
     */
    private static void mostrarLinea(LineaVentaTienda linea) {
        Producto producto = linea.getProducto();
        System.out.println(producto.getReferencia()
                + " (" + producto.getModalidad() + ")"
                + " | cantidad=" + linea.getCantidad()
                + " | precio=" + linea.getPrecioUnitarioAplicado()
                + " | importe=" + linea.getImporte());
    }

    /**
     * Intenta preparar una línea con una cantidad no válida y muestra el
     * rechazo esperado.
     *
     * @param producto producto con el que se intenta preparar la línea.
     * @param cantidad cantidad no válida para la modalidad.
     * @param descripcion descripción del caso probado.
     */
    private static void probarCantidadInvalida(Producto producto,
                                               BigDecimal cantidad,
                                               String descripcion) {
        try {
            new LineaVentaTienda(1, producto, cantidad);
            System.out.println("ERROR: se aceptó una cantidad no válida ("
                    + descripcion + ")");
        } catch (IllegalArgumentException e) {
            System.out.println("Rechazada correctamente la cantidad " + cantidad
                    + " para " + producto.getReferencia()
                    + " (" + descripcion + "): " + e.getMessage());
        } catch (NullPointerException e) {
            System.out.println("Rechazada correctamente la cantidad nula para "
                    + producto.getReferencia() + ": " + e.getMessage());
        }
    }
}
