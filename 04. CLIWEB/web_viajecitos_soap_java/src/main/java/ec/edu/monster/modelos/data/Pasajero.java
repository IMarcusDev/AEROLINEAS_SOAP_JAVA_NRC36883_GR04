package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.enums.TipoPasajero;

import java.time.LocalDate;

// revisado y aprobado por Marcos Escobar
/** Pasajero del carrito. El servidor calcula el tipo con la edad a la fecha del primer vuelo. */
public final class Pasajero {

    private final int numero;
    private final String nombres;
    private final String tipoDocumento;
    private final String numeroDocumento;
    private final LocalDate fechaNacimiento;
    private final TipoPasajero tipo;
    private final Integer acompanante;
    private final boolean titular;

    public Pasajero(int numero, String nombres, String tipoDocumento, String numeroDocumento,
                    LocalDate fechaNacimiento, TipoPasajero tipo, Integer acompanante, boolean titular) {
        this.numero = numero;
        this.nombres = nombres;
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.fechaNacimiento = fechaNacimiento;
        this.tipo = tipo;
        this.acompanante = acompanante;
        this.titular = titular;
    }

    public int getNumero() {
        return numero;
    }

    public String getNombres() {
        return nombres;
    }

    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public TipoPasajero getTipo() {
        return tipo;
    }

    /** Número del adulto que lleva al infante en brazos; null para adultos y niños. */
    public Integer getAcompanante() {
        return acompanante;
    }

    public boolean esTitular() {
        return titular;
    }

    /** Los infantes viajan en brazos y no ocupan asiento. */
    public boolean llevaAsiento() {
        return tipo != TipoPasajero.INFANTE;
    }

    /** Iniciales para la ficha del pasajero en el mapa de asientos. */
    public String iniciales() {
        StringBuilder iniciales = new StringBuilder();
        for (String parte : nombres.trim().split("\\s+")) {
            if (!parte.isEmpty() && iniciales.length() < 2) {
                iniciales.append(Character.toUpperCase(parte.charAt(0)));
            }
        }
        return iniciales.length() == 0 ? String.valueOf(numero) : iniciales.toString();
    }
}
