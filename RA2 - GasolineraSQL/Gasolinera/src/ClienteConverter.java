import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
                +separador+"\"nombre\": "+valorJSON(cliente.getNombre())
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
            Map<String, String> datos = leerObjetoJSON(lineLimpia);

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
        StringBuilder resultado = new StringBuilder("\"");
        for (int i = 0; i < valor.length(); i++) {
            char caracter = valor.charAt(i);
            switch (caracter) {
                case '"' -> resultado.append("\\\"");
                case '\\' -> resultado.append("\\\\");
                case '\b' -> resultado.append("\\b");
                case '\f' -> resultado.append("\\f");
                case '\n' -> resultado.append("\\n");
                case '\r' -> resultado.append("\\r");
                case '\t' -> resultado.append("\\t");
                default -> {
                    if (caracter < 0x20) {
                        resultado.append(String.format("\\u%04x", (int) caracter));
                    } else {
                        resultado.append(caracter);
                    }
                }
            }
        }
        return resultado.append('"').toString();
    }

    /**
     * Lee las propiedades de un objeto JSON sin dividir comas dentro de cadenas.
     */
    private Map<String, String> leerObjetoJSON(String objeto) {
        String contenido = objeto.trim();
        if (!contenido.startsWith("{") || !contenido.endsWith("}")) {
            throw new IllegalArgumentException("El objeto JSON del cliente no es válido");
        }
        contenido = contenido.substring(1, contenido.length() - 1);

        Map<String, String> datos = new java.util.HashMap<>();
        for (String propiedad : separarPropiedades(contenido)) {
            int separador = encontrarSeparador(propiedad, ':');
            if (separador < 0) {
                throw new IllegalArgumentException("La propiedad JSON del cliente no es válida");
            }
            String clave = leerValorJSON(propiedad.substring(0, separador));
            String valor = leerValorJSON(propiedad.substring(separador + 1));
            datos.put(clave, valor);
        }
        return datos;
    }

    private List<String> separarPropiedades(String contenido) {
        List<String> propiedades = new ArrayList<>();
        boolean dentroCadena = false;
        boolean escapado = false;
        int inicio = 0;
        for (int i = 0; i < contenido.length(); i++) {
            char caracter = contenido.charAt(i);
            if (escapado) {
                escapado = false;
            } else if (caracter == '\\' && dentroCadena) {
                escapado = true;
            } else if (caracter == '"') {
                dentroCadena = !dentroCadena;
            } else if (caracter == ',' && !dentroCadena) {
                propiedades.add(contenido.substring(inicio, i));
                inicio = i + 1;
            }
        }
        if (dentroCadena || escapado) {
            throw new IllegalArgumentException("Cadena JSON del cliente sin cerrar");
        }
        if (inicio < contenido.length()) {
            propiedades.add(contenido.substring(inicio));
        }
        return propiedades;
    }

    private int encontrarSeparador(String propiedad, char separador) {
        boolean dentroCadena = false;
        boolean escapado = false;
        for (int i = 0; i < propiedad.length(); i++) {
            char caracter = propiedad.charAt(i);
            if (escapado) {
                escapado = false;
            } else if (caracter == '\\' && dentroCadena) {
                escapado = true;
            } else if (caracter == '"') {
                dentroCadena = !dentroCadena;
            } else if (caracter == separador && !dentroCadena) {
                return i;
            }
        }
        return -1;
    }

    private String leerValorJSON(String valor) {
        String limpio = valor.trim();
        if (limpio.equals("null")) {
            return null;
        }
        if (!limpio.startsWith("\"") || !limpio.endsWith("\"")
                || limpio.length() < 2) {
            return limpio;
        }

        StringBuilder resultado = new StringBuilder();
        for (int i = 1; i < limpio.length() - 1; i++) {
            char caracter = limpio.charAt(i);
            if (caracter != '\\') {
                resultado.append(caracter);
                continue;
            }
            if (++i >= limpio.length() - 1) {
                throw new IllegalArgumentException("Escape JSON incompleto");
            }
            char escape = limpio.charAt(i);
            switch (escape) {
                case '"', '\\', '/' -> resultado.append(escape);
                case 'b' -> resultado.append('\b');
                case 'f' -> resultado.append('\f');
                case 'n' -> resultado.append('\n');
                case 'r' -> resultado.append('\r');
                case 't' -> resultado.append('\t');
                case 'u' -> {
                    if (i + 4 >= limpio.length() - 1) {
                        throw new IllegalArgumentException("Escape Unicode JSON incompleto");
                    }
                    String codigo = limpio.substring(i + 1, i + 5);
                    try {
                        resultado.append((char) Integer.parseInt(codigo, 16));
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException("Escape Unicode JSON no válido", e);
                    }
                    i += 4;
                }
                default -> throw new IllegalArgumentException("Escape JSON no válido");
            }
        }
        return resultado.toString();
    }


}
