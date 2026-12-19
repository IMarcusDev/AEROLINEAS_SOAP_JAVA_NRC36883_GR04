package ec.edu.monster.ws;

import ec.edu.monster.modelos.dto.ResponseDTO;
import ec.edu.monster.modelos.enums.EstadosEnum;
import ec.edu.monster.servicios.ErrorNegocio;
import java.util.logging.Level;
import java.util.logging.Logger;

final class RespuestaSoap {
    static final String NAMESPACE = "http://ws.condor.monster.edu.ec/";
    private static final Logger LOG = Logger.getLogger(RespuestaSoap.class.getName());

    private RespuestaSoap() {
    }

    // revisado y aprobado por Marcos Escobar
    // Captura Throwable para que ningún error (por ejemplo un ExceptionInInitializerError o un
    // driver ausente) llegue al cliente como SOAP Fault.
    static <T extends ResponseDTO> T ejecutar(T respuesta, Operacion<T> operacion) {
        try {
            operacion.ejecutar(respuesta);
        } catch (ErrorNegocio e) {
            respuesta.estado = EstadosEnum.ERROR;
            respuesta.mensaje = e.getMessage();
        } catch (Throwable e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            LOG.log(Level.WARNING, "Error en el servicio SOAP de Cóndor", e);
            respuesta.estado = EstadosEnum.ERROR;
            respuesta.mensaje = "Servicio no disponible, intente más tarde";
        }
        return respuesta;
    }

    interface Operacion<T> {
        void ejecutar(T respuesta) throws Exception;
    }
}
