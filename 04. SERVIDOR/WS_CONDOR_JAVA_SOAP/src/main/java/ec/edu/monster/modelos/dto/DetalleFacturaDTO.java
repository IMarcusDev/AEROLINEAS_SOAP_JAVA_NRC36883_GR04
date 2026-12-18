package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
@XmlAccessorType(XmlAccessType.FIELD)
public class DetalleFacturaDTO {
    public int linea;
    public int numeroPasajero;
    public String pasajero;
    public String tipoPasajero;
    public int idVuelo;
    public String numeroVuelo;
    public String ciudadOrigen;
    public String ciudadDestino;
    public String asiento;
    public String clase;
    public BigDecimal tarifaBase;
    public BigDecimal descuento;
    public BigDecimal recargo;
    public BigDecimal subtotal;
    public long idBoleto;
}
