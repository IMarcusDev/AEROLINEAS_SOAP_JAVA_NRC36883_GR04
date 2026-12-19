package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
public class VueloDTO {
    public int idVuelo;
    public String numeroVuelo;
    public String ciudadOrigen;
    public String ciudadDestino;
    public String horaSalida;
    public String horaLlegada;
    public BigDecimal valor;
    public int capacidad;
    public String situacion;
    // revisado y aprobado por Marcos Escobar
    // Campos agregados al final para no alterar el orden del XSD que ya consume la web.
    public String modeloAvion;
    public int asientosLibres;
    public long duracionMinutos;
}
