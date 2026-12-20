package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// revisado y aprobado por Marcos Escobar
/** Vuelo de Cóndor. La situación solo llega en el catálogo (DISPONIBLE, AGOTADO, VENCIDO o NO_DISPONIBLE). */
public class Vuelo {
    private final int id;
    private final String numero;
    private final String origen;
    private final String destino;
    private final LocalDateTime salida;
    private final LocalDateTime llegada;
    private final BigDecimal valor;
    private final int capacidad;
    private final String situacion;
    private final String modeloAvion;
    private final int asientosLibres;
    private final long duracionMinutos;

    public Vuelo(int id, String numero, String origen, String destino, LocalDateTime salida, LocalDateTime llegada,
                 BigDecimal valor, int capacidad, String situacion, String modeloAvion, int asientosLibres,
                 long duracionMinutos) {
        this.id = id;
        this.numero = numero;
        this.origen = origen;
        this.destino = destino;
        this.salida = salida;
        this.llegada = llegada;
        this.valor = valor;
        this.capacidad = capacidad;
        this.situacion = situacion;
        this.modeloAvion = modeloAvion;
        this.asientosLibres = asientosLibres;
        this.duracionMinutos = duracionMinutos;
    }

    public int getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public String getOrigen() {
        return origen;
    }

    public String getDestino() {
        return destino;
    }

    public LocalDateTime getSalida() {
        return salida;
    }

    public LocalDateTime getLlegada() {
        return llegada;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public String getSituacion() {
        return situacion;
    }

    public String getModeloAvion() {
        return modeloAvion;
    }

    public int getAsientosLibres() {
        return asientosLibres;
    }

    public long getDuracionMinutos() {
        return duracionMinutos;
    }

    public boolean agotado() {
        return asientosLibres <= 0 || "AGOTADO".equals(situacion);
    }

    public boolean disponible() {
        return !agotado() && (situacion == null || "DISPONIBLE".equals(situacion));
    }
}
