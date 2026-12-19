package ec.edu.monster.modelos.excepciones;

// revisado y aprobado por Marcos Escobar: tomado del móvil de EurekaBank (REF) sin cambios de lógica

public class SoapFallaException extends Exception {
    public SoapFallaException(String faultstring) {
        super(faultstring);
    }
}
