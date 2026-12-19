package ec.edu.monster.vista.utils;

import ec.edu.monster.modelos.data.Asiento;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.enums.EstadoAsiento;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

// revisado y aprobado por Marcos Escobar
/**
 * Mapa de asientos en texto, con la nariz arriba: [ ] libre, [X] ocupado, [R] retenido por otro cliente,
 * [1] a [9] los pasajeros de esta compra, ≡ las alas y »SALIDA« las filas de emergencia. El número de fila
 * va en el pasillo y la zona preferente se separa con una línea punteada y su recargo.
 */
public final class MapaAsientosTexto {

    public static final String LEYENDA = "[ ] libre   [X] ocupado   [R] retenido   [1]…[9] pasajeros   ≡ ala   "
            + "»SALIDA« salida de emergencia";

    private static final String SALIDA = "»SALIDA«";
    private static final int MARGEN = 12;

    private MapaAsientosTexto() { }

    // revisado y aprobado por Marcos Escobar
    /**
     * @param actuales    asiento de cada pasajero en la selección (incluye lo que aún no confirma el servidor)
     * @param confirmadas asientos que el servidor ya retiene para este carrito
     * @param activo      número del pasajero que elige ahora; 0 si ninguno
     */
    public static String dibujar(MapaAvion mapa, Map<Integer, String> actuales, Map<Integer, String> confirmadas,
                                 int activo) {
        Map<String, Integer> duenos = new HashMap<>();
        for (Map.Entry<Integer, String> e : actuales.entrySet()) {
            if (e.getValue() != null) {
                duenos.put(e.getValue(), e.getKey());
            }
        }
        String letras = mapa.getLetras();
        int izquierda = mapa.columnasIzquierda();
        int interior = 1 + bloque(izquierda) + 4 + bloque(letras.length() - izquierda) + 1;
        String margen = " ".repeat(MARGEN);

        StringBuilder sb = new StringBuilder();
        sb.append(margen).append("  ╭").append("─".repeat(interior - 4)).append("╮\n");
        String titulo = (mapa.getModelo() == null ? "" : mapa.getModelo());
        sb.append(margen).append(" ╱").append(Texto.centrar(Estilo.negrita(titulo), interior - 2)).append("╲\n");
        sb.append(margen).append('│').append(encabezado(letras, izquierda)).append("│\n");

        for (int fila = 1; fila <= mapa.getFilas(); fila++) {
            boolean ala = fila >= mapa.getFilaAlaInicio() && fila <= mapa.getFilaAlaFin() && mapa.getFilaAlaInicio() > 0;
            boolean emergencia = mapa.getFilasEmergencia().contains(fila);
            boolean preferente = fila <= mapa.getFilasPreferentes();
            String prefijo = Texto.rellenar(emergencia ? Estilo.amarillo(SALIDA) : "", 9, true) + " "
                    + (ala ? Estilo.gris("≡≡") : "  ");
            StringBuilder linea = new StringBuilder(prefijo).append("│ ");
            for (int c = 0; c < letras.length(); c++) {
                if (c == izquierda) {
                    linea.append(Estilo.gris(Texto.rellenar(String.valueOf(fila), 3, true))).append(' ');
                } else if (c > 0) {
                    linea.append(' ');
                }
                linea.append(celda(mapa.asiento(fila + String.valueOf(letras.charAt(c))), duenos, confirmadas,
                        activo, preferente));
            }
            linea.append(" │").append(ala ? Estilo.gris("≡≡") : "  ");
            if (emergencia) {
                linea.append(' ').append(Estilo.amarillo(SALIDA));
            } else if (preferente) {
                linea.append(' ').append(Estilo.amarillo("+" + porcentaje(mapa.getRecargoPreferente())));
            }
            sb.append(linea.toString().stripTrailing()).append('\n');
            if (preferente && fila == mapa.getFilasPreferentes()) {
                sb.append(margen).append('│').append(Estilo.gris(punteado(interior))).append("│ ")
                        .append(Estilo.gris("fin de la zona preferente")).append('\n');
            }
        }
        sb.append(margen).append('╰').append("─".repeat(interior)).append('╯');
        return sb.toString();
    }

    private static int bloque(int columnas) {
        return columnas <= 0 ? 0 : columnas * 4 - 1;
    }

    private static String encabezado(String letras, int izquierda) {
        StringBuilder sb = new StringBuilder(" ");
        for (int c = 0; c < letras.length(); c++) {
            if (c == izquierda) {
                sb.append("    ");
            } else if (c > 0) {
                sb.append(' ');
            }
            sb.append(' ').append(letras.charAt(c)).append(' ');
        }
        return Estilo.negrita(sb.append(' ').toString());
    }

    private static String celda(Asiento asiento, Map<String, Integer> duenos, Map<Integer, String> confirmadas,
                                int activo, boolean preferente) {
        if (asiento == null) {
            return "   ";
        }
        Integer dueno = duenos.get(asiento.getCodigo());
        if (dueno != null) {
            String texto = "[" + dueno + "]";
            boolean confirmado = Objects.equals(confirmadas.get(dueno), asiento.getCodigo());
            texto = confirmado ? Estilo.verde(texto) : Estilo.amarillo(texto);
            return dueno == activo ? Estilo.negrita(texto) : texto;
        }
        if (asiento.getEstado() == EstadoAsiento.OCUPADO) {
            return Estilo.gris("[X]");
        }
        if (asiento.getEstado() == EstadoAsiento.RETENIDO) {
            return Estilo.gris("[R]");
        }
        return preferente || asiento.preferente() ? Estilo.amarillo("[ ]") : "[ ]";
    }

    private static String punteado(int ancho) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ancho; i++) {
            sb.append(i % 2 == 0 ? ' ' : '┈');
        }
        return sb.toString();
    }

    /** 0,30 como «30 %». */
    static String porcentaje(BigDecimal recargo) {
        if (recargo == null) {
            return "0 %";
        }
        return recargo.movePointRight(2).stripTrailingZeros().toPlainString().replace('.', ',') + " %";
    }
}
