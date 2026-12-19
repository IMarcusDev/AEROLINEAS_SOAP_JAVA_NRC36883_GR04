package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

// revisado y aprobado por Marcos Escobar
/** Cabina de un vuelo: filas, letras, pasillo, alas, salidas de emergencia, zona preferente y asientos. */
public final class MapaAvion {

    private final int idVuelo;
    private final String modelo;
    private final int filas;
    private final String letras;
    private final char pasilloDespuesDe;
    private final int filaAlaInicio;
    private final int filaAlaFin;
    private final Set<Integer> filasEmergencia;
    private final int filasPreferentes;
    private final BigDecimal recargoPreferente;
    private final List<Asiento> asientos;
    private final Map<String, Asiento> porCodigo = new HashMap<>();

    public MapaAvion(int idVuelo, String modelo, int filas, String letras, char pasilloDespuesDe, int filaAlaInicio,
                     int filaAlaFin, Set<Integer> filasEmergencia, int filasPreferentes,
                     BigDecimal recargoPreferente, List<Asiento> asientos) {
        this.idVuelo = idVuelo;
        this.modelo = modelo;
        this.filas = filas;
        this.letras = letras;
        this.pasilloDespuesDe = pasilloDespuesDe;
        this.filaAlaInicio = filaAlaInicio;
        this.filaAlaFin = filaAlaFin;
        this.filasEmergencia = Collections.unmodifiableSet(new TreeSet<>(filasEmergencia));
        this.filasPreferentes = filasPreferentes;
        this.recargoPreferente = recargoPreferente;
        this.asientos = Collections.unmodifiableList(new ArrayList<>(asientos));
        for (Asiento asiento : asientos) {
            porCodigo.put(asiento.getCodigo(), asiento);
        }
    }

    public int getIdVuelo() {
        return idVuelo;
    }

    public String getModelo() {
        return modelo;
    }

    public int getFilas() {
        return filas;
    }

    public String getLetras() {
        return letras;
    }

    public char getPasilloDespuesDe() {
        return pasilloDespuesDe;
    }

    public int getFilaAlaInicio() {
        return filaAlaInicio;
    }

    public int getFilaAlaFin() {
        return filaAlaFin;
    }

    public Set<Integer> getFilasEmergencia() {
        return filasEmergencia;
    }

    public int getFilasPreferentes() {
        return filasPreferentes;
    }

    /** Fracción del recargo de los asientos preferentes, por ejemplo 0.30. */
    public BigDecimal getRecargoPreferente() {
        return recargoPreferente;
    }

    public List<Asiento> getAsientos() {
        return asientos;
    }

    public Asiento asiento(String codigo) {
        return codigo == null ? null : porCodigo.get(codigo);
    }

    /** Columna de la letra en la cabina (0 = A), o -1 si el avión no la tiene. */
    public int columna(String letra) {
        return letra == null || letra.isEmpty() ? -1 : letras.indexOf(letra.charAt(0));
    }

    /** Las columnas a la izquierda del pasillo: en el A320, A, B y C. */
    public int columnasIzquierda() {
        int indice = letras.indexOf(pasilloDespuesDe);
        return indice < 0 ? letras.length() / 2 : indice + 1;
    }
}
