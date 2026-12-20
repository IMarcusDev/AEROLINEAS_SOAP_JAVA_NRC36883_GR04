package ec.edu.monster.vista.base;

import java.awt.Component;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Ventanas de confirmación, aviso y elección. Las pantallas no llaman a JOptionPane directamente para que las
 * pruebas sin monitor respondan con DialogosFalsos.
 */
public interface Dialogos {

    /** true si el cliente acepta. */
    boolean confirmar(Component padre, String titulo, String mensaje);

    void mensaje(Component padre, String titulo, String mensaje);

    /** Opción elegida, o null si el cliente cierra la ventana. */
    <T> T elegir(Component padre, String titulo, String mensaje, List<T> opciones);
}
