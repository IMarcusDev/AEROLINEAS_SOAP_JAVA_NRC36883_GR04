package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
public class CuotaDTO {
    public int numeroCuota;
    public String fechaPago;
    public BigDecimal cuota;
    public BigDecimal interes;
    public BigDecimal capital;
    public BigDecimal saldo;
}
