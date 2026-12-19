package ec.edu.monster.pruebas.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.controlador.ValidadorDatos;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.enums.TipoPasajero;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar: copiada del móvil y adaptada a JUnit 5
class ValidadorDatosTest {

    @Test
    public void cedulaConDigitoVerificadorCorrecto() {
        assertTrue(ValidadorDatos.cedulaValida("1712345675"));
        assertFalse(ValidadorDatos.cedulaValida("1712345674"));
    }

    @Test
    public void cedulaConProvinciaTercerDigitoOLongitudIncorrectos() {
        assertFalse(ValidadorDatos.cedulaValida("2512345675"));
        assertFalse(ValidadorDatos.cedulaValida("1762345675"));
        assertFalse(ValidadorDatos.cedulaValida("171234567"));
        assertFalse(ValidadorDatos.cedulaValida("17123456AB"));
        assertFalse(ValidadorDatos.cedulaValida(null));
    }

    @Test
    public void pasaporteDeCincoAVeinteLetrasONumeros() {
        assertTrue(ValidadorDatos.pasaporteValido("ab12345"));
        assertTrue(ValidadorDatos.pasaporteValido("A1234"));
        assertFalse(ValidadorDatos.pasaporteValido("A123"));
        assertFalse(ValidadorDatos.pasaporteValido("AB-12345"));
        assertFalse(ValidadorDatos.pasaporteValido("AB 12345"));
        assertFalse(ValidadorDatos.pasaporteValido("A12345678901234567890"));
    }

    @Test
    public void tipoDePasajeroSegunLaEdadEnElPrimerVuelo() {
        LocalDate viaje = LocalDate.of(2026, 12, 20);
        assertEquals(TipoPasajero.ADULTO, ValidadorDatos.tipoPasajero(LocalDate.of(2014, 12, 20), viaje));
        assertEquals(TipoPasajero.NINO, ValidadorDatos.tipoPasajero(LocalDate.of(2014, 12, 21), viaje));
        assertEquals(TipoPasajero.NINO, ValidadorDatos.tipoPasajero(LocalDate.of(2024, 12, 20), viaje));
        assertEquals(TipoPasajero.INFANTE, ValidadorDatos.tipoPasajero(LocalDate.of(2024, 12, 21), viaje));
        assertEquals(TipoPasajero.INFANTE, ValidadorDatos.tipoPasajero(viaje, viaje));
        assertNull(ValidadorDatos.tipoPasajero(viaje.plusDays(1), viaje));
    }

    @Test
    public void reglasDeInfantesYTotalDePasajeros() {
        assertNull(new ConteoPasajeros(2, 1, 1).error());
        assertNull(new ConteoPasajeros(2, 5, 2).error());
        assertEquals("Debe viajar al menos un adulto", new ConteoPasajeros(0, 2, 0).error());
        assertEquals("Cada infante debe viajar con un adulto distinto", new ConteoPasajeros(1, 0, 2).error());
        assertEquals("El carrito admite hasta 9 pasajeros", new ConteoPasajeros(5, 4, 1).error());

        ConteoPasajeros uno = new ConteoPasajeros(1, 0, 1);
        assertFalse(uno.puedeAgregarInfante());
        assertFalse(uno.puedeQuitarAdulto());
        assertEquals(1, uno.conAsiento());
        assertFalse(new ConteoPasajeros(4, 5, 0).puedeAgregarAdulto());
    }

    @Test
    public void loginYRegistroConLosMensajesDelEcud() {
        assertEquals("Ingrese el usuario", ValidadorDatos.validarLogin(" ", "x").getMensaje());
        assertEquals("Ingrese la clave", ValidadorDatos.validarLogin("ana", "").getMensaje());
        assertTrue(ValidadorDatos.validarLogin("ana", "x").isValido());

        assertError(Campo.CEDULA, "Cédula no válida",
                ValidadorDatos.validarRegistro("1712345674", "Ana", "a@b.ec", "ana", "Clave123!", "Clave123!"));
        assertError(Campo.CORREO, "Correo o usuario no válido",
                ValidadorDatos.validarRegistro("1712345675", "Ana", "ana.ec", "ana", "Clave123!", "Clave123!"));
        assertError(Campo.USUARIO, "Correo o usuario no válido",
                ValidadorDatos.validarRegistro("1712345675", "Ana", "a@b.ec", "a b", "Clave123!", "Clave123!"));
        assertError(Campo.CLAVE, "Ingrese una clave de 8 a 128 caracteres",
                ValidadorDatos.validarRegistro("1712345675", "Ana", "a@b.ec", "ana", "corta", "corta"));
        assertError(Campo.CONFIRMACION, "Las claves no coinciden",
                ValidadorDatos.validarRegistro("1712345675", "Ana", "a@b.ec", "ana", "Clave123!", "Clave124!"));
        assertTrue(ValidadorDatos.validarRegistro("1712345675", "Ana", "A@B.ec", "Ana_1", "Clave123!", "Clave123!")
                .isValido());
    }

    @Test
    public void importeConComaOPuntoYHastaDosDecimales() {
        assertEquals(new BigDecimal("12.50"), ValidadorDatos.importe("12,50"));
        assertEquals(new BigDecimal("100"), ValidadorDatos.importe(" 100 "));
        assertNull(ValidadorDatos.importe("0"));
        assertNull(ValidadorDatos.importe("-5"));
        assertNull(ValidadorDatos.importe("1.234"));
        assertNull(ValidadorDatos.importe("abc"));
        assertNull(ValidadorDatos.importe(""));
    }

    private static void assertError(Campo campo, String mensaje, ValidacionResultado resultado) {
        assertFalse(resultado.isValido());
        assertEquals(campo, resultado.getCampo());
        assertEquals(mensaje, resultado.getMensaje());
    }
}
