package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.ConversionResponseDTO;
import ec.edu.monster.servicios.ConversionService;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.TokenService;
import java.math.BigDecimal;

public final class ConversionController {
    private ConversionController() {
    }

    // revisado y aprobado por Marcos Escobar
    // El importe debe ser mayor que cero (ECUD7).
    public static void convertir(String token, BigDecimal importe, String destino, ConversionResponseDTO respuesta)
            throws InterruptedException {
        TokenService.validar(token);
        if (importe == null || importe.signum() <= 0 || importe.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new ErrorNegocio("Importe no válido");
        }
        String moneda = ConversionService.moneda(destino);
        BigDecimal tasa = ConversionService.tasa(moneda);
        respuesta.importe = importe;
        respuesta.monedaOrigen = "USD";
        respuesta.monedaDestino = moneda;
        respuesta.tasa = tasa;
        respuesta.convertido = ConversionService.convertir(importe, tasa, moneda);
    }
}
