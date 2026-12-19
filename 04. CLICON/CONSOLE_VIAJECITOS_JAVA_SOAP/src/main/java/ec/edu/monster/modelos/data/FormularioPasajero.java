package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.enums.TipoDocumento;

import java.time.LocalDate;

// revisado y aprobado por Marcos Escobar
/**
 * Datos que el cliente escribe para un pasajero. Con «Yo también viajo» (titular) el servidor completa
 * nombres, documento y fecha de nacimiento con los del cliente si llegan vacíos.
 */
public final class FormularioPasajero {

    private final String nombres;
    private final TipoDocumento tipoDocumento;
    private final String numeroDocumento;
    private final LocalDate fechaNacimiento;
    private final Integer acompanante;
    private final boolean titular;

    public FormularioPasajero(String nombres, TipoDocumento tipoDocumento, String numeroDocumento,
                              LocalDate fechaNacimiento, Integer acompanante, boolean titular) {
        this.nombres = nombres;
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.fechaNacimiento = fechaNacimiento;
        this.acompanante = acompanante;
        this.titular = titular;
    }

    public static FormularioPasajero titular(LocalDate fechaNacimiento) {
        return new FormularioPasajero(null, null, null, fechaNacimiento, null, true);
    }

    public String getNombres() {
        return nombres;
    }

    public TipoDocumento getTipoDocumento() {
        return tipoDocumento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public Integer getAcompanante() {
        return acompanante;
    }

    public boolean esTitular() {
        return titular;
    }

    public FormularioPasajero conAcompanante(Integer adulto) {
        return new FormularioPasajero(nombres, tipoDocumento, numeroDocumento, fechaNacimiento, adulto, titular);
    }
}
