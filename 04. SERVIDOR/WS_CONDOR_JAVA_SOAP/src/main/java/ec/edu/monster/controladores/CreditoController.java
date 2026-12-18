package ec.edu.monster.controladores;

import ec.edu.monster.config.Parametros;
import ec.edu.monster.modelos.dto.CreditoResponseDTO;
import ec.edu.monster.modelos.interfaces.CreditoRepository;
import ec.edu.monster.modelos.repositorios.CreditoImplRepository;
import ec.edu.monster.servicios.AmortizacionService;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.TokenService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;

public final class CreditoController {
    private static final CreditoRepository CREDITOS = new CreditoImplRepository();

    private CreditoController() {
    }

    public static CreditoResponseDTO simular(BigDecimal importe, int plazo, LocalDate fecha) {
        validarPlazo(plazo);
        if (importe == null || importe.compareTo(new BigDecimal("0.01")) < 0
                || importe.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new ErrorNegocio("Importe no válido");
        }
        return AmortizacionService.calcular(importe.setScale(2, RoundingMode.HALF_UP), plazo,
                Parametros.TASA_ANUAL, fecha);
    }

    public static void validarPlazo(int plazo) {
        if (plazo < Parametros.PLAZO_MINIMO || plazo > Parametros.PLAZO_MAXIMO) {
            throw new ErrorNegocio("El plazo debe ser de " + Parametros.PLAZO_MINIMO + " a "
                    + Parametros.PLAZO_MAXIMO + " meses");
        }
    }

    public static CreditoResponseDTO consultar(String token, long idCredito) throws SQLException {
        int idCliente = TokenService.validarTipo(token, "CLIENTE").idUsuario();
        return CREDITOS.consultar(idCredito, idCliente);
    }
}
