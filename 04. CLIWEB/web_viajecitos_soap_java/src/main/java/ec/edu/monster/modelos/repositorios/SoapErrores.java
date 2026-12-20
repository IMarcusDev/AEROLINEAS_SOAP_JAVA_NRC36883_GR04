package ec.edu.monster.modelos.repositorios;

import jakarta.xml.ws.WebServiceException;
import jakarta.xml.ws.soap.SOAPFaultException;
import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/** Mensajes de error comunes, los mismos de la consola y el móvil, sin el detalle técnico de la excepción. */
public final class SoapErrores {

    public static final String SIN_CONEXION =
            "No hay conexión a internet. Revise el Wi-Fi o los datos e intente nuevamente.";
    public static final String SIN_SERVIDOR = "No se pudo conectar con el servidor. Intente nuevamente.";
    public static final String NO_DISPONIBLE = "Servicio no disponible, intente más tarde";
    public static final String RESPUESTA_INCOMPLETA = "El servidor envió una respuesta vacía o incompleta.";
    public static final String INESPERADO = "Ocurrió un error inesperado al contactar al servidor.";
    /** Mensaje del servidor de Cóndor para un token vencido o desconocido. */
    public static final String SESION_EXPIRADA = "Sesión inválida o vencida";

    private SoapErrores() { }

    public static String mensaje(Throwable ex) {
        if (ex instanceof SOAPFaultException) {
            return NO_DISPONIBLE;
        }
        return ex instanceof WebServiceException ? SIN_SERVIDOR : INESPERADO;
    }

    public static String mensajeServidor(String mensaje, String porDefecto) {
        return mensaje == null || mensaje.isBlank() ? porDefecto : mensaje.trim();
    }

    /** Cóndor responde «Sesión inválida o vencida»; se aceptan también las variantes con «token». */
    public static boolean esTokenInvalido(String mensaje) {
        if (mensaje == null) {
            return false;
        }
        String texto = mensaje.toLowerCase(Locale.ROOT);
        return texto.contains("token") || texto.contains("sesión inválida") || texto.contains("sesion invalida")
                || texto.contains("sesión expirada") || texto.contains("sesion expirada")
                || texto.contains("sesión vencida");
    }
}
