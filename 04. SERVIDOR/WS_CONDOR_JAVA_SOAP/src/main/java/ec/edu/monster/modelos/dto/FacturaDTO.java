package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
public class FacturaDTO {
    public long numeroFactura;
    public long idBoleto;
    public long idCredito;
    public int idVuelo;
    public int plazoMeses;
    public String pasajero;
    public String correo;
    public String numeroVuelo;
    public String ciudadOrigen;
    public String ciudadDestino;
    public String horaSalida;
    public String asiento;
    public String fecha;
    public String formaPago;
    public String monedaReferencia;
    public String codigoQr;
    public byte[] qrPng;
    public BigDecimal subtotal;
    public BigDecimal iva;
    public BigDecimal total;
    public BigDecimal tasa;
    public BigDecimal totalReferencia;
    public BigDecimal valorCuota;
    public List<CuotaDTO> cuotas = new ArrayList<>();
    // revisado y aprobado por Marcos Escobar
    // En una compra de varios pasajeros, asiento, codigoQr y qrPng corresponden al boleto principal.
    public String codigoReserva;
    public List<DetalleFacturaDTO> detalle = new ArrayList<>();
    public List<BoletoDTO> boletos = new ArrayList<>();
}
