package ec.edu.monster.modelos.excepciones;

// revisado y aprobado por Marcos Escobar: tomado del móvil de EurekaBank (REF) sin cambios de lógica

import java.io.IOException;

public class HttpEstadoException extends IOException {
    private final int codigo;

    public HttpEstadoException(int codigo, String url) {
        super("HTTP " + codigo + " en " + url);
        this.codigo = codigo;
    }

    public int getCodigo() {
        return codigo;
    }
}
