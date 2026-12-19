package ec.edu.monster.servicios;

import ec.edu.monster.config.Parametros;
import ec.edu.monster.modelos.dto.DetalleFacturaDTO;
import java.math.BigDecimal;
import java.math.RoundingMode;

public final class TarifaService {
    private TarifaService() {
    }

    // revisado y aprobado por Marcos Escobar
    // Precio de un pasajero en un tramo. El niño paga 75 % y el infante 10 % de la tarifa base;
    // el asiento preferente suma 30 % sobre la tarifa que paga el pasajero. Cada valor se redondea
    // a dos decimales con HALF_UP y el subtotal es base - descuento + recargo.
    public static DetalleFacturaDTO linea(BigDecimal base, String tipoPasajero, String clase) {
        BigDecimal descuento = BigDecimal.ZERO;
        if ("NINO".equals(tipoPasajero)) {
            descuento = base.multiply(Parametros.DESCUENTO_NINO);
        } else if ("INFANTE".equals(tipoPasajero)) {
            descuento = base.multiply(BigDecimal.ONE.subtract(Parametros.TARIFA_INFANTE));
        }
        descuento = descuento.setScale(2, RoundingMode.HALF_UP);

        BigDecimal recargo = BigDecimal.ZERO.setScale(2);
        if ("PREFERENTE".equals(clase) && !"INFANTE".equals(tipoPasajero)) {
            recargo = base.subtract(descuento).multiply(Parametros.RECARGO_PREFERENTE).setScale(2, RoundingMode.HALF_UP);
        }

        DetalleFacturaDTO linea = new DetalleFacturaDTO();
        linea.tipoPasajero = tipoPasajero;
        linea.clase = clase;
        linea.tarifaBase = base.setScale(2, RoundingMode.HALF_UP);
        linea.descuento = descuento;
        linea.recargo = recargo;
        linea.subtotal = linea.tarifaBase.subtract(descuento).add(recargo);
        return linea;
    }

    // revisado y aprobado por Marcos Escobar
    public static BigDecimal iva(BigDecimal subtotal) {
        return subtotal.multiply(Parametros.IVA).setScale(2, RoundingMode.HALF_UP);
    }
}
