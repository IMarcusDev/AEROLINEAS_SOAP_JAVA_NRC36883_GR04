package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
public class CreditoResponseDTO extends ResponseDTO {
    public long idCredito;
    public int plazoMeses;
    public BigDecimal monto;
    public BigDecimal tasaAnual;
    public BigDecimal valorCuota;
    public List<CuotaDTO> cuotas = new ArrayList<>();
}
