package ec.edu.monster.pruebas;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.Usuario;
import ec.edu.monster.modelos.dto.CreditoResponseDTO;
import ec.edu.monster.modelos.dto.CuotaDTO;
import ec.edu.monster.servicios.AmortizacionService;
import ec.edu.monster.servicios.CodigoQrService;
import ec.edu.monster.servicios.ConversionService;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.HashService;
import ec.edu.monster.servicios.TokenService;
import ec.edu.monster.servicios.Validaciones;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServiciosTest {
    @Test
    void configuracionEsSingleton() {
        assertSame(DBConfig.getInstancia(), DBConfig.getInstancia());
    }

    @Test
    void validaCedulaEcuatoriana() {
        assertTrue(Validaciones.cedulaValida("1710034065"));
        assertFalse(Validaciones.cedulaValida("1710034066"));
        assertFalse(Validaciones.cedulaValida("0000000000"));
    }

    @Test
    void verificaClaveDelSeed() throws Exception {
        String guardada = "00000000000000000000000000000000:d459225be007420d3f48617223eda89d56681c8ba59a664402cc83d7c3e22221";
        assertTrue(HashService.coincide("Cliente123!", guardada));
        assertFalse(HashService.coincide("OtraClave", guardada));
        assertNotEquals(HashService.hash("Cliente123!"), HashService.hash("Cliente123!"));
    }

    @Test
    void cerrarSesionInvalidaToken() {
        String token = TokenService.crear(new Usuario(7, "prueba", "", "CLIENTE"));
        assertEquals(7, TokenService.validarTipo(token, "CLIENTE").idUsuario());
        assertThrows(ErrorNegocio.class, () -> TokenService.validarTipo(token, "EMPLEADO"));
        TokenService.cerrar(token);
        assertThrows(ErrorNegocio.class, () -> TokenService.validar(token));
    }

    @Test
    void emiteQrComoPng() throws Exception {
        String codigo = CodigoQrService.crear();
        assertEquals(codigo, CodigoQrService.validar(codigo));
        assertArrayEquals(new byte[] {(byte) 137, 80, 78, 71},
                java.util.Arrays.copyOf(CodigoQrService.generarPng(codigo), 4));
        assertThrows(ErrorNegocio.class, () -> CodigoQrService.validar("VIAJECITOS|BOLETO|1-1-1-1-1"));
    }

    @Test
    void redondeaJpySinDecimales() {
        assertEquals(new BigDecimal("151"),
                ConversionService.convertir(BigDecimal.ONE, new BigDecimal("150.75"), "JPY"));
    }

    @Test
    void amortizaConCuotaFijaYSaldoCero() {
        CreditoResponseDTO resultado = AmortizacionService.calcular(new BigDecimal("204.70"), 6,
                new BigDecimal("0.165"), LocalDate.of(2026, 1, 31));
        assertEquals(6, resultado.cuotas.size());
        assertEquals("2026-02-28", resultado.cuotas.get(0).fechaPago);
        for (CuotaDTO cuota : resultado.cuotas.subList(0, 5)) {
            assertEquals(resultado.valorCuota, cuota.cuota);
        }
        BigDecimal capital = resultado.cuotas.stream().map(cuota -> cuota.capital).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("204.70"), capital);
        assertEquals(new BigDecimal("0.00"), resultado.cuotas.get(5).saldo);
    }

    @Test
    void amortizaSinInteres() {
        CreditoResponseDTO resultado = AmortizacionService.calcular(new BigDecimal("100.00"), 3,
                BigDecimal.ZERO, LocalDate.of(2026, 1, 1));
        assertEquals(new BigDecimal("33.33"), resultado.valorCuota);
        assertEquals(new BigDecimal("33.34"), resultado.cuotas.get(2).cuota);
        assertEquals(new BigDecimal("0.00"), resultado.cuotas.get(2).saldo);
    }
}
