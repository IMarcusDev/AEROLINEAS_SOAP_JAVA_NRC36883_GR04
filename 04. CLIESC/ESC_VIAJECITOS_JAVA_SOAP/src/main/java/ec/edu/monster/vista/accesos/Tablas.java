package ec.edu.monster.vista.accesos;

import ec.edu.monster.controlador.RutasLogica;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Ruta;
import ec.edu.monster.utils.Formato;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.table.DefaultTableModel;

// revisado y aprobado por Marcos Escobar
/** Piezas comunes de las pantallas de accesos: tablas de solo lectura, alternativas de OSRM y ciudades «UIO – Quito». */
final class Tablas {

    static final String MAS_CORTA = "Más corta";
    static final String MAS_RAPIDA = "Más rápida";
    static final String[] COLUMNAS_RUTAS = {"Ruta", "Distancia", "Duración", ""};

    private Tablas() { }

    // revisado y aprobado por Marcos Escobar
    /** Tabla de una sola selección que no se edita. */
    static JTable tabla(String nombre, String... columnas) {
        DefaultTableModel modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        JTable tabla = new JTable(modelo);
        tabla.setName(nombre);
        tabla.setRowHeight(26);
        tabla.setFillsViewportHeight(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return tabla;
    }

    static DefaultTableModel modelo(JTable tabla) {
        return (DefaultTableModel) tabla.getModel();
    }

    static JScrollPane desplazable(JTable tabla, int filasVisibles) {
        JScrollPane s = new JScrollPane(tabla);
        s.setPreferredSize(new Dimension(720, filasVisibles * 26 + 30));
        return s;
    }

    // revisado y aprobado por Marcos Escobar
    /** Enter o doble clic sobre una fila ejecutan la acción, como el botón de la pantalla. */
    static void alElegir(JTable tabla, Runnable accion) {
        tabla.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "elegirFila");
        tabla.getActionMap().put("elegirFila", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (tabla.isEnabled() && tabla.getSelectedRow() >= 0) {
                    accion.run();
                }
            }
        });
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tabla.isEnabled() && tabla.getSelectedRow() >= 0) {
                    accion.run();
                }
            }
        });
    }

    // revisado y aprobado por Marcos Escobar
    /** Llena la tabla con las alternativas por carretera y las etiquetas «Más corta» y «Más rápida». */
    static void llenarRutas(JTable tabla, ResumenRutas rutas) {
        DefaultTableModel modelo = modelo(tabla);
        modelo.setRowCount(0);
        if (rutas == null) {
            return;
        }
        for (int i = 0; i < rutas.getRutas().size(); i++) {
            Ruta ruta = rutas.getRutas().get(i);
            StringBuilder etiquetas = new StringBuilder();
            if (i == rutas.getMasCorta()) {
                etiquetas.append(MAS_CORTA);
            }
            if (i == rutas.getRecomendada()) {
                etiquetas.append(etiquetas.length() > 0 ? " · " : "").append(MAS_RAPIDA);
            }
            modelo.addRow(new Object[] {"Ruta " + (i + 1), Formato.distancia(ruta.getDistanciaM() / 1000),
                Formato.duracion(RutasLogica.minutos(ruta.getDuracionS())), etiquetas.toString()});
        }
    }

    static JPanel fila(Component... componentes) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.setOpaque(false);
        for (Component c : componentes) {
            p.add(c);
        }
        return p;
    }

    static String ciudad(Ciudad c) {
        return c.getCodigo() + " – " + c.getNombre();
    }

    /** Muestra «UIO – Quito» en las listas de ciudades. */
    static final class RenderCiudad extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean elegido,
                                                      boolean foco) {
            Object texto = valor instanceof Ciudad ? ciudad((Ciudad) valor) : "Seleccione una ciudad";
            return super.getListCellRendererComponent(lista, texto, indice, elegido, foco);
        }
    }
}
