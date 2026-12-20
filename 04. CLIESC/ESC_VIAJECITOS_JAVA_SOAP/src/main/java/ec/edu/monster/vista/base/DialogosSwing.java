package ec.edu.monster.vista.base;

import java.awt.Component;
import java.util.List;
import javax.swing.JOptionPane;

// revisado y aprobado por Marcos Escobar
/** Dialogos con JOptionPane, en español y con «Sí» como opción por omisión de las confirmaciones. */
public class DialogosSwing implements Dialogos {

    private static final Object[] SI_NO = {"Sí", "No"};

    // revisado y aprobado por Marcos Escobar
    @Override
    public boolean confirmar(Component padre, String titulo, String mensaje) {
        int r = JOptionPane.showOptionDialog(padre, mensaje, titulo, JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, SI_NO, SI_NO[0]);
        return r == 0;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void mensaje(Component padre, String titulo, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, titulo, JOptionPane.INFORMATION_MESSAGE);
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    @SuppressWarnings("unchecked")
    public <T> T elegir(Component padre, String titulo, String mensaje, List<T> opciones) {
        if (opciones.isEmpty()) {
            return null;
        }
        Object r = JOptionPane.showInputDialog(padre, mensaje, titulo, JOptionPane.QUESTION_MESSAGE, null,
                opciones.toArray(), opciones.get(0));
        return (T) r;
    }
}
