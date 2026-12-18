package ec.edu.monster.modelos.data;

import java.util.Set;

// revisado y aprobado por Marcos Escobar
// Cabina de un vuelo. Las letras van de izquierda a derecha y el pasillo está en la mitad.
public record Avion(int idAvion, String modelo, int filas, String letras, int filasPreferentes,
        Set<Integer> filasEmergencia, int filaAlaInicio, int filaAlaFin) {
    public char pasilloDespuesDe() {
        return letras.charAt(letras.length() / 2 - 1);
    }

    public int columna(char letra) {
        return letras.indexOf(letra);
    }

    public boolean ventana(char letra) {
        return letra == letras.charAt(0) || letra == letras.charAt(letras.length() - 1);
    }

    public boolean cruzaPasillo(char izquierda, char derecha) {
        return columna(izquierda) == letras.length() / 2 - 1 && columna(derecha) == letras.length() / 2;
    }
}
