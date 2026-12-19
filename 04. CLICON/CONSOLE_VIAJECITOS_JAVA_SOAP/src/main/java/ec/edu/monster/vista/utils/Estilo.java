package ec.edu.monster.vista.utils;

import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Colores ANSI de la consola: rojo para errores, verde para éxito y amarillo para avisos. Se desactivan con
 * --sin-color, con la variable NO_COLOR o si la salida no es una terminal que los entienda.
 */
public final class Estilo {

    private static final String ESC = "\u001B[";
    private static boolean activo;

    private Estilo() { }

    public static void activar(boolean valor) {
        activo = valor;
    }

    public static boolean activo() {
        return activo;
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Decide si se usan colores. En Windows solo se activan en terminales que procesan ANSI (Windows Terminal,
     * VS Code, ConEmu o con TERM definido), porque la consola clásica mostraría los códigos.
     */
    public static boolean soportaColor(String[] args, Map<String, String> entorno, boolean esTerminal, boolean windows) {
        for (String a : args) {
            if ("--sin-color".equalsIgnoreCase(a)) {
                return false;
            }
        }
        if (entorno.containsKey("NO_COLOR")) {
            return false;
        }
        for (String a : args) {
            if ("--color".equalsIgnoreCase(a)) {
                return true;
            }
        }
        if (!esTerminal || "dumb".equalsIgnoreCase(entorno.get("TERM"))) {
            return false;
        }
        if (!windows) {
            return true;
        }
        return entorno.containsKey("WT_SESSION") || entorno.containsKey("TERM_PROGRAM")
                || "ON".equalsIgnoreCase(entorno.get("ConEmuANSI")) || entorno.containsKey("ANSICON")
                || entorno.containsKey("TERM");
    }

    private static String con(String codigo, String texto) {
        return activo && texto != null && !texto.isEmpty() ? ESC + codigo + "m" + texto + ESC + "0m" : texto;
    }

    public static String rojo(String texto) {
        return con("31", texto);
    }

    public static String verde(String texto) {
        return con("32", texto);
    }

    public static String amarillo(String texto) {
        return con("33", texto);
    }

    /** Azul de la marca Viajecitos. */
    public static String marca(String texto) {
        return con("1;36", texto);
    }

    public static String gris(String texto) {
        return con("90", texto);
    }

    public static String negrita(String texto) {
        return con("1", texto);
    }

    /** Fondo claro para la cuota o el pasajero activo. */
    public static String resaltado(String texto) {
        return con("7", texto);
    }
}
