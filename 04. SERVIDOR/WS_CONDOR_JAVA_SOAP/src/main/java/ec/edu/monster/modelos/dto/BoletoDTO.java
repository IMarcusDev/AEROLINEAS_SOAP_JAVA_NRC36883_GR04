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
}
