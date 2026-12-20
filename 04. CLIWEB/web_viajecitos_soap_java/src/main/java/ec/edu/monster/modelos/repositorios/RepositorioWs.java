package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.ws.EstadosEnum;
import ec.edu.monster.ws.ResponseDTO;
import jakarta.xml.ws.BindingProvider;
import java.util.function.Function;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/**
 * Base de los repositorios: pide a la clase generada por wsimport un puerto por llamada (los puertos no son
 * seguros entre hilos), le asigna la URL configurada y 15 segundos de espera, y traduce la respuesta.
 *
 * @param <P> interfaz del servicio generada por wsimport
 */
abstract class RepositorioWs<P> {

    private final String url;
    private final Supplier<P> puertos;

    protected RepositorioWs(String urlBase, String servicio, Supplier<P> puertos) {
        this.url = urlBase + servicio;
        this.puertos = puertos;
    }

    private P puerto() {
        P puerto = puertos.get();
        var contexto = ((BindingProvider) puerto).getRequestContext();
        contexto.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, url);
        contexto.put("com.sun.xml.ws.connect.timeout", SoapConfig.TIEMPO_ESPERA_MS);
        contexto.put("com.sun.xml.ws.request.timeout", SoapConfig.TIEMPO_ESPERA_MS);
        return puerto;
    }

    /**
     * Respuesta sin estado: incompleta. ERROR del servidor: su mensaje (o sesión vencida). OK: los datos
     * extraídos. No reintenta, porque una compra no debe repetirse sola.
     */
    protected <R extends ResponseDTO, T> Resultado<T> invocar(Function<P, R> operacion, String porDefecto,
                                                              Function<R, T> extraer) {
        try {
            R respuesta = operacion.apply(puerto());
            if (respuesta == null || respuesta.getEstado() == null) {
                return Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA);
            }
            if (respuesta.getEstado() != EstadosEnum.OK) {
                String mensaje = SoapErrores.mensajeServidor(respuesta.getMensaje(), porDefecto);
                return SoapErrores.esTokenInvalido(mensaje) ? Resultado.sesionExpirada(SoapErrores.SESION_EXPIRADA)
                        : Resultado.error(mensaje);
            }
            return Resultado.ok(extraer.apply(respuesta), Conversor.texto(respuesta.getMensaje()));
        } catch (RuntimeException e) {
            return Resultado.error(SoapErrores.mensaje(e));
        }
    }
}
