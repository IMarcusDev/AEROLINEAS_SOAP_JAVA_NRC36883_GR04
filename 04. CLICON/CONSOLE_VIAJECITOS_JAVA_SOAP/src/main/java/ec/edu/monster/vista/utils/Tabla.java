package ec.edu.monster.vista.utils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// revisado y aprobado por Marcos Escobar
/** Tabla con bordes Unicode (┌─┬─┐). Las columnas numéricas se alinean a la derecha. */
public class Tabla {

    private final String[] encabezados;
    private final boolean[] derecha;
    private final List<String[]> filas = new ArrayList<>();
    private final Set<Integer> separadores = new HashSet<>();
    private final Set<Integer> resaltadas = new HashSet<>();

    public Tabla(String... encabezados) {
        this.encabezados = encabezados;
        this.derecha = new boolean[encabezados.length];
    }

    public Tabla derecha(int... columnas) {
        for (int c : columnas) {
            derecha[c] = true;
        }
        return this;
    }

    public Tabla fila(String... celdas) {
        String[] completa = new String[encabezados.length];
        for (int i = 0; i < completa.length; i++) {
            completa[i] = i < celdas.length && celdas[i] != null ? celdas[i] : "";
        }
        filas.add(completa);
        return this;
    }

    /** Marca la última fila agregada (por ejemplo, la cuota que se paga). */
    public Tabla resaltar() {
        if (!filas.isEmpty()) {
            resaltadas.add(filas.size() - 1);
        }
        return this;
    }

    /** Una línea divisoria antes de la próxima fila, para los totales. */
    public Tabla separador() {
        separadores.add(filas.size());
        return this;
    }

    public boolean vacia() {
        return filas.isEmpty();
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public String toString() {
        int[] anchos = new int[encabezados.length];
        for (int i = 0; i < encabezados.length; i++) {
            anchos[i] = Texto.ancho(encabezados[i]);
            for (String[] f : filas) {
                anchos[i] = Math.max(anchos[i], Texto.ancho(f[i]));
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append(borde('┌', '┬', '┐', anchos)).append('\n');
        sb.append(linea(encabezados, anchos, true, false)).append('\n');
        sb.append(borde('├', '┼', '┤', anchos)).append('\n');
        for (int i = 0; i < filas.size(); i++) {
            if (separadores.contains(i) && i > 0) {
                sb.append(borde('├', '┼', '┤', anchos)).append('\n');
            }
            sb.append(linea(filas.get(i), anchos, false, resaltadas.contains(i))).append('\n');
        }
        sb.append(borde('└', '┴', '┘', anchos));
        return sb.toString();
    }

    private static String borde(char izquierda, char medio, char derecha, int[] anchos) {
        StringBuilder sb = new StringBuilder().append(izquierda);
        for (int i = 0; i < anchos.length; i++) {
            sb.append("─".repeat(anchos[i] + 2)).append(i == anchos.length - 1 ? derecha : medio);
        }
        return sb.toString();
    }

    private String linea(String[] celdas, int[] anchos, boolean encabezado, boolean resaltada) {
        StringBuilder sb = new StringBuilder("│");
        for (int i = 0; i < celdas.length; i++) {
            String celda = " " + Texto.rellenar(celdas[i], anchos[i], derecha[i]) + " ";
            if (encabezado) {
                celda = Estilo.negrita(celda);
            } else if (resaltada) {
                celda = Estilo.resaltado(Texto.sinEstilo(celda));
            }
            sb.append(celda).append('│');
        }
        return sb.toString();
    }
}
