package ec.edu.monster.modelos.data;

import java.math.BigDecimal;

public record PagoQr(String codigo, BigDecimal total, String estado, Factura factura) {
    public boolean pagado() {
        return "PAGADO".equals(estado);
    }
}
