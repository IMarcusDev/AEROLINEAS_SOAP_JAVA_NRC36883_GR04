package ec.edu.monster.modelos.servicios;

public class ErrorWeb extends RuntimeException {
    public ErrorWeb(String mensaje) {
        super(mensaje);
    }
}
