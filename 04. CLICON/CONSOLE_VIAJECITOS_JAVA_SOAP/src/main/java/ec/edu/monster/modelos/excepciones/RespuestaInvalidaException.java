package ec.edu.monster.modelos.excepciones;

// revisado y aprobado por Marcos Escobar: tomado del móvil de EurekaBank (REF) sin cambios de lógica

public class RespuestaInvalidaException extends Exception {
    public RespuestaInvalidaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
