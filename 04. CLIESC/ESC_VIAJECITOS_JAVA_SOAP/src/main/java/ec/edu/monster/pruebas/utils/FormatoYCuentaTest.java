package ec.edu.monster.pruebas.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.controlador.CuentaRegresiva;
import ec.edu.monster.utils.Formato;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar: copiada del móvil y adaptada a JUnit 5
class FormatoYCuentaTest {

    @Test
    public void importesConComaYJpySinDecimales() {
        assertEquals("1.250,50 EUR", Formato.importe(new BigDecimal("1250.5"), "eur"));
        assertEquals("15.632 JPY", Formato.importe(new BigDecimal("15632.4"), "JPY"));
        assertEquals("15.633 JPY", Formato.importe(new BigDecimal("15632.5"), "JPY"));
        assertEquals("$178,00", Formato.precio(new BigDecimal("178")));
        assertEquals("—", Formato.precio(null));
        assertEquals("0,92404", Formato.tasa(new BigDecimal("0.924040")));
        assertEquals("156", Formato.tasa(new BigDecimal("156.000")));
    }

    @Test
    public void horasFechasYDuraciones() {
        assertEquals("07:05", Formato.hora(LocalDateTime.of(2026, 12, 20, 7, 5)));
        assertEquals("dom 20 dic", Formato.fechaCorta(LocalDate.of(2026, 12, 20)));
        assertEquals("20/12/2026 17:00", Formato.fechaHora(LocalDateTime.of(2026, 12, 20, 17, 0)));
        assertEquals("55 min", Formato.duracion(55));
        assertEquals("1 h", Formato.duracion(60));
        assertEquals("7 h 40 min", Formato.duracion(460));
        assertEquals("850 m", Formato.distancia(0.85));
        assertEquals("3,4 km", Formato.distancia(3.42));
        assertEquals("431 km", Formato.distancia(431.25));
    }

    @Test
    public void cuentaRegresivaEnMinutosYSegundosConAvisoEnElUltimoMinuto() {
        Instant vence = Instant.parse("2026-12-18T15:10:00Z");
        long diez = CuentaRegresiva.restantes(vence, Instant.parse("2026-12-18T15:00:00Z"));
        assertEquals(600, diez);
        assertEquals("10:00", CuentaRegresiva.texto(diez));
        assertFalse(CuentaRegresiva.enAviso(diez));

        long casi = CuentaRegresiva.restantes(vence, Instant.parse("2026-12-18T15:09:00.300Z"));
        assertEquals(60, casi);
        assertEquals("01:00", CuentaRegresiva.texto(casi));
        assertTrue(CuentaRegresiva.enAviso(casi));

        long vencida = CuentaRegresiva.restantes(vence, Instant.parse("2026-12-18T15:10:05Z"));
        assertEquals(0, vencida);
        assertEquals("00:00", CuentaRegresiva.texto(vencida));
        assertTrue(CuentaRegresiva.vencida(vencida));
        assertFalse(CuentaRegresiva.enAviso(vencida));
    }
}
