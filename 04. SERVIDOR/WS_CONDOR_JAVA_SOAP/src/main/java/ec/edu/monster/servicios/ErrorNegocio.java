package ec.edu.monster.servicios;

public class ErrorNegocio extends RuntimeException {
    public ErrorNegocio(String mensaje) {
        super(mensaje);
    }
}
