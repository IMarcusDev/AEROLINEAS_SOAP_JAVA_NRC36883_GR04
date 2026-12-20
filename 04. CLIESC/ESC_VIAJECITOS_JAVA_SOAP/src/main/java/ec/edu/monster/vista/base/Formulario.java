package ec.edu.monster.vista.base;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

// revisado y aprobado por Marcos Escobar
/** Formulario de dos columnas (etiqueta y campo) con GridBagLayout, para no repetir las restricciones en cada pantalla. */
public class Formulario extends JPanel {

    private int fila;

    public Formulario() {
        super(new GridBagLayout());
        setOpaque(false);
    }

    // revisado y aprobado por Marcos Escobar
    public Formulario fila(JLabel etiqueta, JComponent campo) {
        GridBagConstraints e = base(0);
        e.anchor = GridBagConstraints.LINE_START;
        add(etiqueta, e);
        GridBagConstraints c = base(1);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        add(campo, c);
        fila++;
        return this;
    }

    /** Un componente que ocupa las dos columnas, por ejemplo los botones. */
    public Formulario fila(JComponent componente) {
        GridBagConstraints c = base(0);
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.LINE_START;
        add(componente, c);
        fila++;
        return this;
    }

    private GridBagConstraints base(int columna) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = columna;
        c.gridy = fila;
        c.insets = new Insets(5, 0, 5, 12);
        return c;
    }
}
