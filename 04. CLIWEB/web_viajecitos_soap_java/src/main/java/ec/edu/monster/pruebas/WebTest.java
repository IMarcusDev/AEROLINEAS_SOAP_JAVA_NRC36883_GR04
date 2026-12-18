package ec.edu.monster.pruebas;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.filtros.AuthFilter;
import ec.edu.monster.filtros.CsrfFilter;
import ec.edu.monster.modelos.data.Busqueda;
import ec.edu.monster.modelos.data.Reserva;
import ec.edu.monster.modelos.servicios.ErrorWeb;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WebTest {
    @Test
    void fechaDeHoyEsValidaYUnaFechaPasadaNo() {
        assertDoesNotThrow(() -> new Busqueda("UIO", "GYE", Busqueda.hoy().toString()).validar());
        assertThrows(ErrorWeb.class,
                () -> new Busqueda("UIO", "GYE", Busqueda.hoy().minusDays(1).toString()).validar());
    }

    @Test
    void rechazaRutaRepetidaYFechaInvalida() {
        assertThrows(ErrorWeb.class, () -> Busqueda.validarRuta("UIO", "UIO"));
        assertThrows(ErrorWeb.class, () -> new Busqueda("UIO", "GYE", "2026-02-30").validar());
    }

    @Test
    void calculaIvaYEquivalenteJpy() {
        assertEquals(new BigDecimal("26.70"), Reserva.calcularIva(new BigDecimal("178"), new BigDecimal("0.15")));
        assertEquals(new BigDecimal("151"), Reserva.equivalente(BigDecimal.ONE, new BigDecimal("150.60"), "JPY"));
    }

    @Test
    void validaFormaPlazoYMoneda() {
        assertEquals(0, Reserva.validarPago("CONTADO", null, 3, 18));
        assertEquals(6, Reserva.validarPago("CREDITO", "6", 3, 18));
        assertThrows(ErrorWeb.class, () -> Reserva.validarPago("CREDITO", "19", 3, 18));
        assertThrows(ErrorWeb.class, () -> Reserva.validarPago("OTRO", "6", 3, 18));
        assertThrows(ErrorWeb.class, () -> Reserva.validarMoneda(null, List.of("USD")));
    }

    @Test
    void reservaConservaSuClaveAlRecibirFactura() {
        var reserva = new Reserva(3, "UIO", "GYE", "1A", "CONTADO", 0, "USD");
        String clave = reserva.getClave();
        assertNotEquals(new Reserva(3, "UIO", "GYE", "1A", "CONTADO", 0, "USD").getClave(), clave);
        reserva.setFactura(42);
        assertEquals(clave, reserva.getClave());
        assertEquals(42L, reserva.getFactura());
    }

    @Test
    void validaTokenCsrfYPermisos() {
        assertTrue(CsrfFilter.coincide("77b5", "77b5"));
        assertFalse(CsrfFilter.coincide("77b5", "77b6"));
        assertFalse(CsrfFilter.coincide(null, "77b5"));
        assertTrue(AuthFilter.permitido("/compra", "CLIENTE"));
        assertFalse(AuthFilter.permitido("/compra", "EMPLEADO"));
        assertTrue(AuthFilter.permitido("/admin-oficinas", "EMPLEADO"));
        assertFalse(AuthFilter.permitido("/admin-oficinas", "CLIENTE"));
    }

    @Test
    void configuraPuertoSoapIndependienteDelClienteWeb() {
        assertEquals("http://localhost:8080/WS_CONDOR_JAVA_SOAP/VueloWebService",
                WsConfig.endpoint("http://localhost:8080/WS_CONDOR_JAVA_SOAP", "VueloWebService"));
        assertThrows(IllegalArgumentException.class, () -> WsConfig.endpoint("file:///temporal", "VueloWebService"));
    }
}
