import java.time.LocalDate;
import java.util.function.Function;

public class ClienteConverter implements CSVConverter<Cliente>, JSONConverter<Cliente>{
    //Clase destinada a convertir objetos Cliente en cualquier formato que se desee implementar.
    //También sirve para reconvertir otros formatos en un objeto Cliente.
    String separador;

    public ClienteConverter(String separador) {
        this.separador = separador;
    }


    //CSV
    @Override
    public Function<Cliente, String> toCSV() {
        return cliente -> cliente.getID()
                +separador+cliente.getNombre()
                +separador+cliente.getTelefono()
                +separador+cliente.getEmail()
                +separador+cliente.getMatricula();
    }

    @Override
    public Function<String, Cliente> fromCSV() {
        return line -> {
            String[] separado = line.split(java.util.regex.Pattern.quote(separador), -1);
            if (separado.length == 4) {
                return new Cliente(Integer.parseInt(separado[0]),
                        separado[1], valorOpcional(separado[2]), valorOpcional(separado[3]));
            }
            if (separado.length == 5) {
                return new Cliente(Integer.parseInt(separado[0]),
                        separado[1], valorOpcional(separado[2]),
                        valorOpcional(separado[3]), valorOpcional(separado[4]));
            }
            throw new IllegalArgumentException("La línea CSV del cliente tiene un formato no válido");
        };
    }


    //JSON
    @Override
    public Function<Cliente, String> toJSON() {
        return cliente -> "\t\t{\"id\": "+cliente.getID()
                +separador+"\"nombre\": "+"\""+cliente.getNombre()+"\""
                +separador+"\"telefono\": "+valorJSON(cliente.getTelefono())
                +separador+"\"email\": "+valorJSON(cliente.getEmail())
                +separador+"\"matricula\": "+valorJSON(cliente.getMatricula())+"}";
    }

    @Override
    public Function<String, Cliente> fromJSON() {
        return line -> {
            String lineLimpia = line.trim();
            if (lineLimpia.endsWith(",")) {
                lineLimpia = lineLimpia.substring(0, lineLimpia.length() - 1);
            }
            lineLimpia = lineLimpia.replaceFirst("^\\{", "")
                    .replaceFirst("\\}$", "");

            java.util.Map<String, String> datos = new java.util.HashMap<>();
            for (String campo : lineLimpia.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")) {
                String[] claveValor = campo.split(":", 2);
                if (claveValor.length == 2) {
                    datos.put(limpiarJSON(claveValor[0]), limpiarJSON(claveValor[1]));
                }
            }

            String email = datos.get("email");
            return new Cliente(Integer.parseInt(datos.get("id")),
                    datos.get("nombre"),
                    valorOpcional(datos.get("telefono")),
                    valorOpcional(email),
                    valorOpcional(datos.get("matricula")));
        };
    }

    /**
     * Convierte un valor textual de persistencia a null cuando no está informado.
     */
    private String valorOpcional(String valor) {
        return valor == null || valor.isBlank() || valor.equalsIgnoreCase("null")
                ? null : valor;
    }

    /**
     * Prepara un dato opcional como valor JSON o null.
     */
    private String valorJSON(String valor) {
        if (valor == null) {
            return "null";
        }
        return "\"" + valor.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /**
     * Quita espacios y comillas exteriores de una clave o valor JSON.
     */
    private String limpiarJSON(String valor) {
        String limpio = valor.trim();
        if (limpio.startsWith("\"") && limpio.endsWith("\"") && limpio.length() >= 2) {
            return limpio.substring(1, limpio.length() - 1)
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\");
        }
        return limpio.equals("null") ? null : limpio;
    }


}
