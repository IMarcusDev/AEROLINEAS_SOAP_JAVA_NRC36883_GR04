package ec.edu.monster.integracion;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Lector JSON mínimo para la respuesta de OSRM, sin dependencias. Devuelve Map (objeto), List (arreglo),
 * String, Double, Boolean o null. Una entrada mal formada lanza IllegalArgumentException.
 */
public final class LectorJson {

    private final String texto;
    private int pos;

    private LectorJson(String texto) {
        this.texto = texto;
    }

    // revisado y aprobado por Marcos Escobar
    public static Object leer(String texto) {
        if (texto == null) {
            throw new IllegalArgumentException("JSON vacío");
        }
        LectorJson lector = new LectorJson(texto);
        lector.espacios();
        Object valor = lector.valor();
        lector.espacios();
        if (lector.pos != texto.length()) {
            throw lector.error("contenido sobrante");
        }
        return valor;
    }

    /** El objeto raíz, o IllegalArgumentException si la raíz no es un objeto. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> objeto(String texto) {
        Object valor = leer(texto);
        if (!(valor instanceof Map)) {
            throw new IllegalArgumentException("Se esperaba un objeto JSON");
        }
        return (Map<String, Object>) valor;
    }

    // ------------------------------------------------------------------ consultas tolerantes, como opt* de org.json

    @SuppressWarnings("unchecked")
    public static Map<String, Object> objeto(Object padre, String clave) {
        Object valor = padre instanceof Map ? ((Map<String, Object>) padre).get(clave) : null;
        return valor instanceof Map ? (Map<String, Object>) valor : null;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> arreglo(Object padre, String clave) {
        Object valor = padre instanceof Map ? ((Map<String, Object>) padre).get(clave) : null;
        return valor instanceof List ? (List<Object>) valor : null;
    }

    @SuppressWarnings("unchecked")
    public static String texto(Object padre, String clave) {
        Object valor = padre instanceof Map ? ((Map<String, Object>) padre).get(clave) : null;
        return valor instanceof String ? (String) valor : "";
    }

    /** NaN si no hay número con esa clave. */
    @SuppressWarnings("unchecked")
    public static double numero(Object padre, String clave) {
        Object valor = padre instanceof Map ? ((Map<String, Object>) padre).get(clave) : null;
        return valor instanceof Double ? (Double) valor : Double.NaN;
    }

    // ------------------------------------------------------------------ análisis

    private Object valor() {
        if (pos >= texto.length()) {
            throw error("fin inesperado");
        }
        char c = texto.charAt(pos);
        switch (c) {
            case '{':
                return objetoInterno();
            case '[':
                return arregloInterno();
            case '"':
                return cadena();
            case 't':
                return literal("true", Boolean.TRUE);
            case 'f':
                return literal("false", Boolean.FALSE);
            case 'n':
                return literal("null", null);
            default:
                if (c == '-' || (c >= '0' && c <= '9')) {
                    return numeroInterno();
                }
                throw error("carácter inesperado '" + c + "'");
        }
    }

    private Map<String, Object> objetoInterno() {
        Map<String, Object> mapa = new LinkedHashMap<>();
        pos++;
        espacios();
        if (consumir('}')) {
            return mapa;
        }
        while (true) {
            espacios();
            if (pos >= texto.length() || texto.charAt(pos) != '"') {
                throw error("se esperaba una clave");
            }
            String clave = cadena();
            espacios();
            esperar(':');
            espacios();
            mapa.put(clave, valor());
            espacios();
            if (consumir('}')) {
                return mapa;
            }
            esperar(',');
        }
    }

    private List<Object> arregloInterno() {
        List<Object> lista = new ArrayList<>();
        pos++;
        espacios();
        if (consumir(']')) {
            return lista;
        }
        while (true) {
            espacios();
            lista.add(valor());
            espacios();
            if (consumir(']')) {
                return lista;
            }
            esperar(',');
        }
    }

    private String cadena() {
        StringBuilder sb = new StringBuilder();
        pos++;
        while (pos < texto.length()) {
            char c = texto.charAt(pos++);
            if (c == '"') {
                return sb.toString();
            }
            if (c != '\\') {
                sb.append(c);
                continue;
            }
            if (pos >= texto.length()) {
                break;
            }
            char e = texto.charAt(pos++);
            switch (e) {
                case '"': sb.append('"'); break;
                case '\\': sb.append('\\'); break;
                case '/': sb.append('/'); break;
                case 'b': sb.append('\b'); break;
                case 'f': sb.append('\f'); break;
                case 'n': sb.append('\n'); break;
                case 'r': sb.append('\r'); break;
                case 't': sb.append('\t'); break;
                case 'u':
                    if (pos + 4 > texto.length()) {
                        throw error("escape \\u incompleto");
                    }
                    try {
                        sb.append((char) Integer.parseInt(texto.substring(pos, pos + 4), 16));
                    } catch (NumberFormatException ex) {
                        throw error("escape \\u no válido");
                    }
                    pos += 4;
                    break;
                default:
                    throw error("escape no válido");
            }
        }
        throw error("cadena sin cerrar");
    }

    private Double numeroInterno() {
        int inicio = pos;
        while (pos < texto.length() && "+-0123456789.eE".indexOf(texto.charAt(pos)) >= 0) {
            pos++;
        }
        try {
            return Double.valueOf(texto.substring(inicio, pos));
        } catch (NumberFormatException e) {
            throw error("número no válido");
        }
    }

    private Object literal(String palabra, Object valor) {
        if (!texto.startsWith(palabra, pos)) {
            throw error("literal no válido");
        }
        pos += palabra.length();
        return valor;
    }

    private void espacios() {
        while (pos < texto.length() && Character.isWhitespace(texto.charAt(pos))) {
            pos++;
        }
    }

    private boolean consumir(char c) {
        if (pos < texto.length() && texto.charAt(pos) == c) {
            pos++;
            return true;
        }
        return false;
    }

    private void esperar(char c) {
        if (!consumir(c)) {
            throw error("se esperaba '" + c + "'");
        }
    }

    private IllegalArgumentException error(String detalle) {
        return new IllegalArgumentException("JSON no válido en la posición " + pos + ": " + detalle);
    }
}
