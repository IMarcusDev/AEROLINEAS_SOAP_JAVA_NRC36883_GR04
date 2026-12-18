package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
public class ConversionResponseDTO extends ResponseDTO {
    public List<String> monedas = new ArrayList<>();
    public String monedaOrigen;
    public String monedaDestino;
    public BigDecimal importe;
    public BigDecimal tasa;
    public BigDecimal convertido;
}
