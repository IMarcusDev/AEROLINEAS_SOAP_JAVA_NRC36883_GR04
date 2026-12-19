package ec.edu.monster.vista.utils;

// revisado y aprobado por Marcos Escobar
/** La entrada se cerró (Ctrl+Z, Ctrl+D o fin del archivo): el programa se despide sin mostrar un error. */
public class EntradaTerminada extends RuntimeException {
    public EntradaTerminada() {
        super("Fin de la entrada");
    }
}
