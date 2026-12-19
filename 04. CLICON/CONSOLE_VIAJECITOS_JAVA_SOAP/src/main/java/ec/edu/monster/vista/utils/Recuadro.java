package ec.edu.monster.vista.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Texto dentro de un marco, con el título sobre el borde superior. */
public final class Recuadro {

    /** Simple para datos, doble para lo destacado y redondeado para los pases de abordar. */
    public enum Marco {
        SIMPLE("┌─┐│└┘├┤"), DOBLE("╔═╗║╚╝╠╣"), REDONDO("╭─╮│╰╯├┤");

        private final String piezas;

        Marco(String piezas) {
            this.piezas = piezas;
        }

        char p(int i) {
            return piezas.charAt(i);
        }
    }

    /** Una línea con este texto exacto se dibuja como divisoria; PERFORADA dibuja el talón del pase. */
    public static final String DIVISORIA = "\u0000-";
    public static final String PERFORADA = "\u0000~";

    private Recuadro() { }

    public static String de(Marco marco, String titulo, String... lineas) {
        return de(marco, titulo, 0, Arrays.asList(lineas));
    }

    // revisado y aprobado por Marcos Escobar
    public static String de(Marco marco, String titulo, int anchoMinimo, List<String> lineas) {
        List<String> contenido = new ArrayList<>(lineas);
        int ancho = Math.max(anchoMinimo, titulo == null ? 0 : Texto.ancho(titulo) + 4);
        for (String l : contenido) {
            if (!DIVISORIA.equals(l) && !PERFORADA.equals(l)) {
                ancho = Math.max(ancho, Texto.ancho(l));
            }
        }
        StringBuilder sb = new StringBuilder();
        String superior;
        if (titulo == null || titulo.isEmpty()) {
            superior = String.valueOf(marco.p(1)).repeat(ancho + 2);
        } else {
            String t = " " + titulo + " ";
            superior = String.valueOf(marco.p(1)).repeat(2) + Estilo.negrita(t)
                    + String.valueOf(marco.p(1)).repeat(Math.max(0, ancho - Texto.ancho(t)));
        }
        sb.append(marco.p(0)).append(superior).append(marco.p(2)).append('\n');
        for (String l : contenido) {
            if (DIVISORIA.equals(l)) {
                sb.append(marco.p(6)).append(String.valueOf(marco.p(1)).repeat(ancho + 2)).append(marco.p(7));
            } else if (PERFORADA.equals(l)) {
                StringBuilder puntos = new StringBuilder();
                for (int i = 0; i < ancho + 2; i++) {
                    puntos.append(i % 2 == 0 ? ' ' : '┈');
                }
                sb.append(marco.p(6)).append(puntos).append(marco.p(7));
            } else {
                sb.append(marco.p(3)).append(' ').append(Texto.rellenar(l, ancho, false)).append(' ').append(marco.p(3));
            }
            sb.append('\n');
        }
        sb.append(marco.p(4)).append(String.valueOf(marco.p(1)).repeat(ancho + 2)).append(marco.p(5));
        return sb.toString();
    }
}
