package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
@XmlAccessorType(XmlAccessType.FIELD)
public class CarritoDTO {
    public String idCarrito;
    public String estado;
    public String creado;
    public String vence;
    public String ahora;
    public long segundosRestantes;
    public boolean extendido;
    public List<TramoDTO> tramos = new ArrayList<>();
    public List<PasajeroDTO> pasajeros = new ArrayList<>();
    public String titular;
    public int asientosNecesarios;
    public List<DetalleFacturaDTO> lineas = new ArrayList<>();
    public BigDecimal subtotal;
    public BigDecimal iva;
    public BigDecimal total;
    public boolean listoParaPagar;
    // Mensaje para el cliente cuando una operación cambió el carrito más de lo pedido.
    public String aviso;
}
