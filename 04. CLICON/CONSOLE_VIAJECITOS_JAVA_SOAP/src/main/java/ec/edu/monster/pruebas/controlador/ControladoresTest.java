package ec.edu.monster.pruebas.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.controlador.LoginControlador;
import ec.edu.monster.controlador.VerificacionControlador;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.enums.Perfil;
import ec.edu.monster.modelos.interfaces.ConversionRepositorio;
import ec.edu.monster.modelos.interfaces.LoginRepositorio;
import ec.edu.monster.pruebas.apoyo.Datos;
import ec.edu.monster.servicios.SesionServicio;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar: copiada del móvil y adaptada a JUnit 5
class ControladoresTest {

    private static final List<String> MONEDAS = Arrays.asList("USD", "EUR", "JPY");

    @Test
    public void conversionValidaImporteYMonedaAntesDeLlamarAlServidor() {
        List<String> llamadas = new ArrayList<>();
        ConversionControlador c = new ConversionControlador(conversion(llamadas, null), Datos.cliente());
        assertEquals("Ingrese un importe válido en USD", c.convertir("0", "EUR", MONEDAS).getMensaje());
        assertEquals("Ingrese un importe válido en USD", c.convertir("", "EUR", MONEDAS).getMensaje());
        assertEquals("Seleccione una moneda válida", c.convertir("10", null, MONEDAS).getMensaje());
        assertEquals("Seleccione una moneda válida", c.convertir("10", "ABC", MONEDAS).getMensaje());
        assertTrue(llamadas.isEmpty());
    }

    @Test
    public void conversionSinSesionOConTokenVencidoBorraLaSesion() {
        List<String> llamadas = new ArrayList<>();
        assertTrue(new ConversionControlador(conversion(llamadas, null), Datos.sinSesion())
                .convertir("10", "EUR", MONEDAS).isSesionExpirada());
        assertTrue(llamadas.isEmpty());

        SesionServicio sesion = Datos.cliente();
        Resultado<Conversion> r = new ConversionControlador(
                conversion(llamadas, Resultado.sesionExpirada("Sesión inválida o vencida")), sesion)
                .convertir("10,5", "EUR", MONEDAS);
        assertTrue(r.isSesionExpirada());
        assertFalse(sesion.estaAutenticado());
        assertEquals(Arrays.asList("tok-cliente 10.5 EUR"), llamadas);
    }

    @Test
    public void verificarBoletoLimpiaElCodigoYAvisaSiEstaVacio() {
        List<String> codigos = new ArrayList<>();
        VerificacionControlador c = new VerificacionControlador(codigo -> {
            codigos.add(codigo);
            return Resultado.error("Boleto no registrado");
        });
        assertEquals("Ingrese el código QR del boleto", c.verificar("  \n").getMensaje());
        assertTrue(codigos.isEmpty());
        assertEquals("Boleto no registrado", c.verificar(" VIAJECITOS|BOLETO|abc \n").getMensaje());
        assertEquals(Arrays.asList("VIAJECITOS|BOLETO|abc"), codigos);
        assertEquals("Boleto no registrado",
                new VerificacionControlador(codigo -> Resultado.<Boleto>ok(null, "")).verificar("x").getMensaje());
    }

    @Test
    public void registroIniciaSesionYLogoutLaBorraAunqueElServidorFalle() {
        List<String> llamadas = new ArrayList<>();
        SesionServicio sesion = Datos.sinSesion();
        LoginControlador c = new LoginControlador(new LoginRepositorio() {
            @Override
            public Resultado<Sesion> login(String usuario, String clave) {
                llamadas.add("login " + usuario);
                return Resultado.ok(new Sesion("nuevo", Perfil.CLIENTE, usuario), "Sesión iniciada");
            }

            @Override
            public Resultado<Void> registrar(String cedula, String nombres, String correo, String usuario, String clave) {
                llamadas.add("registrar " + cedula + " " + correo + " " + usuario);
                return Resultado.ok(null, "Cliente registrado");
            }

            @Override
            public Resultado<Void> logout(String token) {
                llamadas.add("logout " + token);
                return Resultado.error("No se pudo conectar con el servidor.");
            }
        }, sesion);

        Resultado<Sesion> r = c.registrar("1712345675", " Ana ", "Ana@Correo.EC", "Ana", "Clave123!", "Clave123!");
        assertEquals("Cliente registrado", r.getMensaje());
        assertEquals("nuevo", sesion.getToken());
        assertEquals(Arrays.asList("registrar 1712345675 ana@correo.ec ana", "login ana"), llamadas);

        assertEquals("Sesión cerrada", c.logout().getMensaje());
        assertNull(sesion.getSesion());
        assertEquals("logout nuevo", llamadas.get(2));
    }

    private static ConversionRepositorio conversion(List<String> llamadas, Resultado<Conversion> respuesta) {
        return new ConversionRepositorio() {
            @Override
            public Resultado<List<String>> monedas() {
                return Resultado.ok(MONEDAS, "");
            }

            @Override
            public Resultado<Conversion> convertir(String token, BigDecimal importe, String moneda) {
                llamadas.add(token + " " + importe.toPlainString() + " " + moneda);
                return respuesta;
            }
        };
    }
}
