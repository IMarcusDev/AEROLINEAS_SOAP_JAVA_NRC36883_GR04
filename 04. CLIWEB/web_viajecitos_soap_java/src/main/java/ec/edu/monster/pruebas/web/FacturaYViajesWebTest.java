package ec.edu.monster.pruebas.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import ec.edu.monster.controladores.FacturaWeb;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.enums.TipoPasajero;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/** Pruebas de T6d: helpers de factura, pases de abordar (embarque, clase, «En brazos», QR) y forma de pago. */
class FacturaYViajesWebTest {

    @Test
    void calculaEmbarqueTreintaMinutosAntesYEtiquetaClase() {
        LocalDateTime salida = LocalDateTime.of(2026, 12, 20, 17, 0);
        assertEquals("16:30", FacturaWeb.embarque(salida));
        assertEquals("—", FacturaWeb.embarque(null));
        assertEquals("Preferente", FacturaWeb.etiquetaClase("PREFERENTE"));
        assertEquals("Económica", FacturaWeb.etiquetaClase("ECONOMICA"));
        assertEquals("—", FacturaWeb.etiquetaClase(null));
    }

    @Test
    void formateaAsientoDeInfanteYFormaDePago() {
        Boleto infante = new Boleto(1, "Emilia Torres", "CO103", "UIO", "GYE",
                LocalDateTime.of(2026, 12, 20, 17, 0), LocalDateTime.of(2026, 12, 20, 17, 55),
                null, "EMITIDO", "RLVW9Y", TipoPasajero.INFANTE, "Carlos Torres", "QR-INF",
                "ECONOMICA", 2, new byte[]{1, 2, 3});
        Boleto adulto = new Boleto(2, "Carlos Torres", "CO103", "UIO", "GYE",
                LocalDateTime.of(2026, 12, 20, 17, 0), LocalDateTime.of(2026, 12, 20, 17, 55),
                "7E", "EMITIDO", "RLVW9Y", TipoPasajero.ADULTO, null, "QR-ADU",
                "ECONOMICA", 2, null);

        assertEquals("En brazos · Carlos Torres", FacturaWeb.etiquetaAsiento(infante));
        assertEquals("7E", FacturaWeb.etiquetaAsiento(adulto));
        assertEquals("Crédito 12 m", FacturaWeb.etiquetaPago("CREDITO", 12));
        assertEquals("Contado", FacturaWeb.etiquetaPago("CONTADO", 0));

        Map<Long, String> qrs = FacturaWeb.qrsBase64(List.of(infante, adulto));
        assertEquals(Base64.getEncoder().encodeToString(new byte[]{1, 2, 3}), qrs.get(1L));
        assertNull(qrs.get(2L));
    }

    @Test
    void formateaPnrEspaciadoYEtiquetaTipo() {
        assertEquals("R L V W 9 Y", FacturaWeb.pnrEspaciado("RLVW9Y"));
        assertEquals("—", FacturaWeb.pnrEspaciado(null));
        assertEquals("Niño", FacturaWeb.etiquetaTipo(TipoPasajero.NINO));
        assertEquals("Infante", FacturaWeb.etiquetaTipo(TipoPasajero.INFANTE));
        assertEquals("Adulto", FacturaWeb.etiquetaTipo(TipoPasajero.ADULTO));
    }
}
