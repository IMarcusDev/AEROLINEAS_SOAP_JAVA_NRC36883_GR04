package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;

@XmlAccessorType(XmlAccessType.FIELD)
public class BoletoDTO {
    public long idBoleto;
    public String pasajero;
    public String numeroVuelo;
    public String ciudadOrigen;
    public String ciudadDestino;
    public String horaSalida;
    public String asiento;
    public String estado;
    // revisado y aprobado por Marcos Escobar
    public String codigoReserva;
    public String tipoPasajero;
    public boolean esInfante;
    public String acompanante;
    public String codigoQr;
    public byte[] qrPng;
    public int idVuelo;
    public String horaLlegada;
    public String clase;
    public int grupoAbordaje;
}
