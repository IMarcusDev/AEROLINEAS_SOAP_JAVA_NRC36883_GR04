package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
public class CiudadDTO {
    public String codigo;
    public String nombre;
    public String provincia;
    public String pais;
    public BigDecimal latitud;
    public BigDecimal longitud;
}
