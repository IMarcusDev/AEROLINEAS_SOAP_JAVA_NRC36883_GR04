package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.util.ArrayList;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
public class CompraResponseDTO extends ResponseDTO {
    public FacturaDTO factura;
    public List<FacturaDTO> facturas = new ArrayList<>();
    public BoletoDTO boleto;
}
