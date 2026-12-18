package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
public class OficinaDTO {
    public int idOficina;
    public String nombre;
    public String direccion;
    public String ciudad;
    public String tipo;
    public String horario;
    public String telefono;
    public String estado;
    public BigDecimal latitud;
    public BigDecimal longitud;
}
