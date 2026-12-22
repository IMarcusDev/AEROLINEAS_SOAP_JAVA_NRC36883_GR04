package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(propOrder = {"codigo", "estadoQr", "total", "qrPng", "factura"})
public class PagoQrResponseDTO extends ResponseDTO {
    public String codigo;
    public String estadoQr;
    public BigDecimal total;
    public byte[] qrPng;
    public FacturaDTO factura;
}
