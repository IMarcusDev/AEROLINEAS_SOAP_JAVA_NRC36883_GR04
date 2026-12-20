package ec.edu.monster.pruebas.apoyo;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.JLabel;

// revisado y aprobado por Marcos Escobar
/** Busca los controles de una pantalla por su nombre (setName) y reúne sus textos, sin API solo para pruebas. */
public final class Componentes {

    private Componentes() { }

    /** Primer componente visible o no con ese nombre; falla si no existe. */
    public static <T extends Component> T buscar(Container raiz, String nombre, Class<T> tipo) {
        T c = buscarOpcional(raiz, nombre, tipo);
        if (c == null) {
            throw new AssertionError("No se encontró el componente «" + nombre + "»");
        }
        return c;
    }

    public static <T extends Component> T buscarOpcional(Container raiz, String nombre, Class<T> tipo) {
        for (Component c : raiz.getComponents()) {
            if (nombre.equals(c.getName()) && tipo.isInstance(c)) {
                return tipo.cast(c);
            }
            if (c instanceof Container) {
                T dentro = buscarOpcional((Container) c, nombre, tipo);
                if (dentro != null) {
                    return dentro;
                }
            }
        }
        return null;
    }

    /** Textos de las etiquetas y botones visibles, en orden, unidos por saltos de línea. */
    public static String textos(Container raiz) {
        List<String> textos = new ArrayList<>();
        reunir(raiz, textos);
        return String.join("\n", textos);
    }

    private static void reunir(Container raiz, List<String> textos) {
        for (Component c : raiz.getComponents()) {
            if (!c.isVisible()) {
                continue;
            }
            if (c instanceof JLabel) {
                textos.add(((JLabel) c).getText());
            } else if (c instanceof AbstractButton) {
                textos.add(((AbstractButton) c).getText());
            }
            if (c instanceof Container) {
                reunir((Container) c, textos);
            }
        }
    }
}
