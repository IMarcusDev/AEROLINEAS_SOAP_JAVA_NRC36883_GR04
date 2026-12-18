package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import ec.edu.monster.modelos.servicios.ErrorWeb;

public class Reserva {
    private final String clave = UUID.randomUUID().toString();
    private final int idVuelo;
    private final String origen;
    private final String destino;
    private final String asiento;
    private final String pago;
    private final int plazo;
    private final String moneda;
    private Long factura;

    public Reserva(int idVuelo, String origen, String destino, String asiento, String pago, int plazo, String moneda) {
        this.idVuelo = idVuelo;
        this.origen = origen;
        this.destino = destino;
        this.asiento = asiento;
        this.pago = pago;
        this.plazo = plazo;
        this.moneda = moneda;
    }

    public String getClave() { return clave; }
    public int getIdVuelo() { return idVuelo; }
    public String getOrigen() { return origen; }
    public String getDestino() { return destino; }
    public String getAsiento() { return asiento; }
    public String getPago() { return pago; }
    public int getPlazo() { return plazo; }
    public String getMoneda() { return moneda; }
    public Long getFactura() { return factura; }
    public void setFactura(long factura) { this.factura = factura; }

    public static BigDecimal calcularIva(BigDecimal subtotal, BigDecimal iva) {
        return subtotal.multiply(iva).setScale(2, RoundingMode.HALF_UP);
    }

    public static int validarPago(String pago, String plazo, int minimo, int maximo) {
        if ("CONTADO".equals(pago)) {
            return 0;
        }
        if (!"CREDITO".equals(pago)) {
            throw new ErrorWeb("Seleccione la forma de pago");
        }
        int meses;
        try {
            meses = Integer.parseInt(plazo);
        } catch (NumberFormatException e) {
            meses = 0;
        }
        if (meses < minimo || meses > maximo) {
            throw new ErrorWeb("El plazo debe ser de " + minimo + " a " + maximo + " meses");
        }
        return meses;
    }

    public static String validarMoneda(String moneda, List<String> disponibles) {
        if (moneda == null || !disponibles.contains(moneda)) {
            throw new ErrorWeb("Seleccione una moneda válida");
        }
        return moneda;
    }

    public static BigDecimal equivalente(BigDecimal valor, BigDecimal tasa, String moneda) {
        return valor.multiply(tasa).setScale("JPY".equals(moneda) ? 0 : 2, RoundingMode.HALF_UP);
    }
}
