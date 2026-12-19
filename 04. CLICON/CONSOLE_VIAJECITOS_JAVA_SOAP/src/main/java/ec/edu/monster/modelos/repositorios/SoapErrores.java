package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.modelos.excepciones.RespuestaInvalidaException;
import ec.edu.monster.modelos.excepciones.SoapFallaException;
import java.io.IOException;
import java.net.MalformedURLException;
import java.util.Locale;

// revisado y aprobado por Marcos Escobar: tomado del móvil de Viajecitos con los mismos mensajes
public final class SoapErrores {

    public static final String SIN_CONEXION = "No hay conexión a internet. Revise el Wi-Fi o los datos e intente nuevamente.";
    public static final String SIN_SERVIDOR = "No se pudo conectar con el servidor. Intente nuevamente.";
    public static final String RESPUESTA_INCOMPLETA = "El servidor envió una respuesta vacía o incompleta.";
    /** Mensaje del servidor de Cóndor para un token vencido o desconocido. */
    public static final String SESION_EXPIRADA = "Sesión inválida o vencida";

    private SoapErrores() { }

    // revisado y aprobado por Marcos Escobar: la consola no muestra el detalle técnico de la excepción
    public static String mensaje(Throwable ex) {
        return mensajeAmigable(ex);
    }

    private static String mensajeAmigable(Throwable ex) {
        if (ex instanceof SoapFallaException) {
            return "Servicio no disponible, intente más tarde";
        }
        if (ex instanceof RespuestaInvalidaException) {
            return RESPUESTA_INCOMPLETA;
        }
        if (ex instanceof MalformedURLException) {
            return "La dirección del servidor está mal configurada.";
        }
        if (ex instanceof IOException) {
            return SIN_SERVIDOR;
        }
        return "Ocurrió un error inesperado al contactar al servidor.";
    }

    public static String mensajeServidor(String mensaje, String porDefecto) {
        return mensaje == null || mensaje.trim().isEmpty() ? porDefecto : mensaje.trim();
    }

    // revisado y aprobado por Marcos Escobar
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
