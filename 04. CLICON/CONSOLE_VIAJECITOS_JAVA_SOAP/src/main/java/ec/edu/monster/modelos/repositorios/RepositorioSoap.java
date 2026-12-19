package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.excepciones.RespuestaInvalidaException;
import ec.edu.monster.modelos.excepciones.SoapFallaException;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.SoapConstructorPeticion;
import ec.edu.monster.modelos.soap.SoapLectorRespuesta;
import ec.edu.monster.modelos.soap.SoapTransporte;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

// revisado y aprobado por Marcos Escobar: tomado de REF; se agregan entero(), logico() y desdeElementos()
/** Base de los repositorios SOAP: envía la petición y traduce la respuesta estructurada del servidor. */
abstract class RepositorioSoap {

    private final String url;
    private final SoapTransporte transporte;
    private final VerificadorRed red;

    protected RepositorioSoap(String urlBase, String servicio, SoapTransporte transporte, VerificadorRed red) {
        this.url = urlBase + servicio;
        this.transporte = transporte;
        this.red = red;
    }

    protected SoapConstructorPeticion peticion(String operacion) {
        return new SoapConstructorPeticion(SoapConfig.NAMESPACE, operacion);
    }

    protected SoapLectorRespuesta enviar(SoapConstructorPeticion peticion)
            throws IOException, RespuestaInvalidaException, SoapFallaException {
        return new SoapLectorRespuesta(transporte.enviar(url, peticion.construir()));
    }

    /**
     * Sin red: error. Respuesta sin estado: incompleta. ERROR del servidor: su mensaje (o sesión vencida).
     * OK: los datos extraídos. No reintenta, porque una compra no debe repetirse sola.
     */
    protected <T> Resultado<T> invocar(SoapConstructorPeticion peticion, String porDefecto,
                                       Function<SoapLectorRespuesta, T> extraer) {
        if (red.sinRed()) {
            return Resultado.error(SoapErrores.SIN_CONEXION);
        }
        try {
            SoapLectorRespuesta respuesta = enviar(peticion);
            if (respuesta.estado() == null) {
                return Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA);
            }
            if (!respuesta.estadoOk()) {
                return fallo(respuesta, porDefecto);
            }
            return Resultado.ok(extraer.apply(respuesta), textoOVacio(respuesta.texto("mensaje")));
        } catch (Exception e) {
            return Resultado.error(SoapErrores.mensaje(e));
        }
    }

    protected static <T> Resultado<T> fallo(SoapLectorRespuesta respuesta, String porDefecto) {
        String mensaje = SoapErrores.mensajeServidor(respuesta.texto("mensaje"), porDefecto);
        return SoapErrores.esTokenInvalido(mensaje)
                ? Resultado.sesionExpirada(SoapErrores.SESION_EXPIRADA)
                : Resultado.error(mensaje);
    }

    /** Convierte cada elemento de una lista (identificado por su campo clave) con el constructor indicado. */
    protected static <T> List<T> desdeRegistros(SoapLectorRespuesta respuesta, String campoClave,
                                                Function<Function<String, String>, T> construir) {
        List<T> elementos = new ArrayList<>();
        for (Map<String, String> registro : respuesta.registros(campoClave)) {
            elementos.add(construir.apply(registro::get));
        }
        return elementos;
    }

    // revisado y aprobado por Marcos Escobar
    /** Igual que desdeRegistros, pero solo con los elementos de ese nombre que cuelgan de &lt;return&gt;. */
    protected static <T> List<T> desdeElementos(SoapLectorRespuesta respuesta, String elemento,
                                                Function<Function<String, String>, T> construir) {
        List<T> elementos = new ArrayList<>();
        for (Map<String, String> registro : respuesta.registrosEn(elemento)) {
            elementos.add(construir.apply(registro::get));
        }
        return elementos;
    }

    protected static BigDecimal decimal(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(texto.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // revisado y aprobado por Marcos Escobar
    protected static int entero(String texto, int porDefecto) {
        if (texto == null || texto.trim().isEmpty()) {
            return porDefecto;
        }
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            return porDefecto;
        }
    }

    // revisado y aprobado por Marcos Escobar
    protected static double real(String texto) {
        BigDecimal valor = decimal(texto);
        return valor == null ? Double.NaN : valor.doubleValue();
    }

    // revisado y aprobado por Marcos Escobar
    protected static boolean logico(String texto) {
        return "true".equalsIgnoreCase(texto == null ? "" : texto.trim());
    }

    protected static String textoOVacio(String texto) {
        return texto != null ? texto : "";
    }
}
