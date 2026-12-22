package ec.edu.monster.modelos.data;

import java.math.BigDecimal;

public record PagoQr(String estado, BigDecimal total, byte[] imagen, Factura factura) {
    public boolean pagado() {
        return "PAGADO".equals(estado);
    }
}
