package ec.edu.monster.vista.utils;

import java.util.regex.Pattern;

// revisado y aprobado por Marcos Escobar
/** Ancho visible del texto en la terminal: sin códigos ANSI y sin las marcas de acento combinadas. */
public final class Texto {

    private static final Pattern ANSI = Pattern.compile("\u001B\\[[0-9;]*m");

    private Texto() { }

    public static String sinEstilo(String texto) {
        return texto == null ? "" : ANSI.matcher(texto).replaceAll("");
    }

    public static int ancho(String texto) {
        String limpio = sinEstilo(texto);
        int ancho = 0;
        for (int i = 0; i < limpio.length(); ) {
            int cp = limpio.codePointAt(i);
            int tipo = Character.getType(cp);
            if (tipo != Character.NON_SPACING_MARK && tipo != Character.ENCLOSING_MARK && cp != 0x200B) {
                ancho++;
            }
            i += Character.charCount(cp);
        }
        return ancho;
    }

    /** Rellena con espacios a la derecha (o a la izquierda si alinearDerecha) hasta el ancho visible. */
    public static String rellenar(String texto, int ancho, boolean alinearDerecha) {
        String base = texto == null ? "" : texto;
        int faltan = Math.max(0, ancho - ancho(base));
        return alinearDerecha ? " ".repeat(faltan) + base : base + " ".repeat(faltan);
    }

    public static String centrar(String texto, int ancho) {
        String base = texto == null ? "" : texto;
        int faltan = Math.max(0, ancho - ancho(base));
        return " ".repeat(faltan / 2) + base + " ".repeat(faltan - faltan / 2);
    }

    /** Recorta texto sin estilo al ancho dado, terminando en «…». */
    public static String cortar(String texto, int ancho) {
        String base = texto == null ? "" : texto;
        if (ancho(base) <= ancho) {
            return base;
        }
        String limpio = sinEstilo(base);
        return ancho <= 1 ? "…" : limpio.substring(0, Math.max(0, ancho - 1)) + "…";
    }

    /** «RL3WQ6» como «R L 3 W Q 6», para leer el código en voz alta. */
    public static String espaciado(String texto) {
        StringBuilder sb = new StringBuilder();
        String base = texto == null ? "" : texto;
        for (int i = 0; i < base.length(); i++) {
            sb.append(i == 0 ? "" : " ").append(base.charAt(i));
        }
        return sb.toString();
    }
}
