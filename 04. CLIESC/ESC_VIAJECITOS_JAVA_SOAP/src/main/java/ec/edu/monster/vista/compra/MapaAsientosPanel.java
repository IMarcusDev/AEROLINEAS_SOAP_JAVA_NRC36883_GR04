package ec.edu.monster.vista.compra;

import ec.edu.monster.modelos.data.Asiento;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.enums.EstadoAsiento;
import ec.edu.monster.vista.base.Tema;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;

// revisado y aprobado por Marcos Escobar
/**
 * Mapa de asientos del escritorio, con el mismo orden del mapa de la consola y el Canvas del móvil: la nariz
 * arriba, las letras, el pasillo después de la letra que indica el avión con el número de fila, «≡» en las filas
 * del ala, «SALIDA» en las de emergencia y la zona preferente con su recargo. Cada asiento es un botón con el color
 * de su clase y estado; los ocupados y retenidos por otro cliente están deshabilitados.
 */
final class MapaAsientosPanel extends JPanel {

    static final Color LIBRE = new Color(0xE3EEF9);
    static final Color PREFERENTE = new Color(0xFFE3A3);
    static final Color OCUPADO = new Color(0xC4CAD3);
    static final Color RETENIDO = new Color(0xD8CBE6);
    static final Color CONFIRMADO = new Color(0x2E7D32);
    static final Color POR_ENVIAR = new Color(0xE0A800);
    static final String SALIDA = "SALIDA";
    static final String ALA = "≡";

    private final Map<String, JToggleButton> botones = new HashMap<>();

    // revisado y aprobado por Marcos Escobar
    /**
     * @param actuales    asiento de cada pasajero en la selección (incluye lo que aún no confirma el servidor)
     * @param confirmadas asientos que el servidor ya retiene para este carrito
     * @param activo      pasajero que elige ahora; su asiento se ve seleccionado
     * @param alTocar     recibe el código del asiento pulsado
     */
    MapaAsientosPanel(MapaAvion mapa, Map<Integer, String> actuales, Map<Integer, String> confirmadas, int activo,
                      Consumer<String> alTocar) {
        super(new GridBagLayout());
        setName("mapaAsientos");
        setOpaque(true);
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xB8C7D9), 2, true),
                Tema.margen(10)));
        Map<String, Integer> duenos = new HashMap<>();
        for (Map.Entry<Integer, String> e : actuales.entrySet()) {
            if (e.getValue() != null) {
                duenos.put(e.getValue(), e.getKey());
            }
        }
        String letras = mapa.getLetras();
        int izquierda = mapa.columnasIzquierda();
        int columnas = letras.length() + 5;
        int pasillo = 2 + izquierda;

        add(new Nariz(mapa.getModelo()), celda(0, 0, columnas));
        for (int c = 0; c < letras.length(); c++) {
            JLabel letra = Tema.etiqueta(String.valueOf(letras.charAt(c)), Tema.subtitulo(), Tema.SECUNDARIO);
            letra.setHorizontalAlignment(SwingConstants.CENTER);
            add(letra, celda(columna(c, izquierda), 1, 1));
        }
        int y = 2;
        for (int fila = 1; fila <= mapa.getFilas(); fila++) {
            boolean ala = mapa.getFilaAlaInicio() > 0 && fila >= mapa.getFilaAlaInicio() && fila <= mapa.getFilaAlaFin();
            boolean emergencia = mapa.getFilasEmergencia().contains(fila);
            boolean preferente = fila <= mapa.getFilasPreferentes();
            if (emergencia) {
                add(salida("salida-" + fila), celda(0, y, 1));
            }
            if (ala) {
                add(ala("alaIzquierda-" + fila), celda(1, y, 1));
            }
            for (int c = 0; c < letras.length(); c++) {
                Asiento asiento = mapa.asiento(fila + String.valueOf(letras.charAt(c)));
                if (asiento != null) {
                    JToggleButton boton = boton(asiento, duenos, confirmadas, activo, preferente, alTocar);
                    botones.put(asiento.getCodigo(), boton);
                    add(boton, celda(columna(c, izquierda), y, 1));
                }
            }
            JLabel numero = Tema.etiqueta(String.valueOf(fila), getFont(), Tema.SECUNDARIO);
            numero.setName("fila-" + fila);
            numero.setHorizontalAlignment(SwingConstants.CENTER);
            numero.setPreferredSize(new Dimension(30, 30));
            add(numero, celda(pasillo, y, 1));
            if (ala) {
                add(ala("alaDerecha-" + fila), celda(columnas - 2, y, 1));
            }
            if (emergencia) {
                add(salida("salidaDerecha-" + fila), celda(columnas - 1, y, 1));
            } else if (preferente) {
                JLabel recargo = Tema.etiqueta("+" + porcentaje(mapa.getRecargoPreferente()), getFont(), Tema.AVISO);
                recargo.setName("recargo-" + fila);
                add(recargo, celda(columnas - 1, y, 1));
            }
            y++;
            if (preferente && fila == mapa.getFilasPreferentes()) {
                JSeparator linea = new JSeparator();
                linea.setForeground(Tema.AVISO);
                add(linea, celdaAncha(2, y, letras.length() + 1));
                JLabel fin = Tema.etiqueta("fin de la zona preferente", getFont().deriveFont(Font.ITALIC, 11f),
                        Tema.AVISO);
                fin.setName("finPreferente");
                add(fin, celda(columnas - 2, y, 2));
                y++;
            }
        }
    }

    /** Columna de la letra en la grilla: salida y ala a la izquierda, luego el pasillo tras columnasIzquierda. */
    private static int columna(int indiceLetra, int izquierda) {
        return 2 + indiceLetra + (indiceLetra >= izquierda ? 1 : 0);
    }

    // revisado y aprobado por Marcos Escobar
    private static JToggleButton boton(Asiento a, Map<String, Integer> duenos, Map<Integer, String> confirmadas,
                                       int activo, boolean filaPreferente, Consumer<String> alTocar) {
        JToggleButton b = new JToggleButton();
        b.setName("asiento-" + a.getCodigo());
        b.setMargin(new Insets(0, 0, 0, 0));
        b.setPreferredSize(new Dimension(40, 32));
        b.setFocusPainted(true);
        b.setFont(b.getFont().deriveFont(Font.BOLD));
        b.setOpaque(true);
        boolean preferente = filaPreferente || a.preferente();
        Integer dueno = duenos.get(a.getCodigo());
        String estado;
        if (dueno != null) {
            boolean confirmado = Objects.equals(confirmadas.get(dueno), a.getCodigo());
            b.setText(String.valueOf(dueno));
            b.setBackground(confirmado ? CONFIRMADO : POR_ENVIAR);
            b.setForeground(Color.WHITE);
            b.setSelected(dueno == activo);
            estado = "pasajero " + dueno + (confirmado ? ", retenido" : ", por enviar");
        } else if (a.getEstado() == EstadoAsiento.OCUPADO) {
            b.setText("×");
            b.setBackground(OCUPADO);
            b.setEnabled(false);
            estado = EstadoAsiento.OCUPADO.getDescripcion();
        } else if (a.getEstado() == EstadoAsiento.RETENIDO) {
            b.setText("R");
            b.setBackground(RETENIDO);
            b.setEnabled(false);
            estado = EstadoAsiento.RETENIDO.getDescripcion();
        } else {
            b.setBackground(preferente ? PREFERENTE : LIBRE);
            estado = EstadoAsiento.LIBRE.getDescripcion();
        }
        String descripcion = "Asiento " + a.getCodigo() + (a.isVentana() ? ", ventana" : "")
                + (preferente ? ", preferente" : ", económica") + (a.isSalidaEmergencia() ? ", salida de emergencia" : "")
                + ", " + estado;
        b.setToolTipText(descripcion);
        b.getAccessibleContext().setAccessibleName(descripcion);
        b.addActionListener(e -> alTocar.accept(a.getCodigo()));
        return b;
    }

    private static JLabel salida(String nombre) {
        JLabel l = Tema.etiqueta(SALIDA, new Font(Font.SANS_SERIF, Font.BOLD, 10), Tema.ERROR);
        l.setName(nombre);
        l.setHorizontalAlignment(SwingConstants.CENTER);
        return l;
    }

    private static JLabel ala(String nombre) {
        JLabel l = Tema.etiqueta(ALA, new Font(Font.MONOSPACED, Font.BOLD, 16), Tema.SECUNDARIO);
        l.setName(nombre);
        l.setToolTipText("Fila sobre el ala");
        return l;
    }

    private static GridBagConstraints celda(int x, int y, int ancho) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = ancho;
        c.insets = new Insets(2, 2, 2, 2);
        return c;
    }

    private static GridBagConstraints celdaAncha(int x, int y, int ancho) {
        GridBagConstraints c = celda(x, y, ancho);
        c.fill = GridBagConstraints.HORIZONTAL;
        return c;
    }

    /** Botón del asiento, o null si el avión no lo tiene. */
    JToggleButton boton(String codigo) {
        return botones.get(codigo);
    }

    /** 0,30 como «30 %». */
    static String porcentaje(BigDecimal recargo) {
        if (recargo == null) {
            return "0 %";
        }
        return recargo.movePointRight(2).stripTrailingZeros().toPlainString().replace('.', ',') + " %";
    }

    // revisado y aprobado por Marcos Escobar
    /** Nariz del avión: media elipse con el modelo, arriba del mapa. */
    private static final class Nariz extends JPanel {
        private final String modelo;

        Nariz(String modelo) {
            this.modelo = modelo == null ? "" : modelo;
            setName("nariz");
            setOpaque(false);
            setPreferredSize(new Dimension(220, 56));
            getAccessibleContext().setAccessibleName("Parte delantera del avión " + this.modelo);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(new Color(0xEEF3F8));
            g2.fillArc(4, 4, w - 8, (h - 4) * 2, 0, 180);
            g2.setColor(new Color(0xB8C7D9));
            g2.drawArc(4, 4, w - 8, (h - 4) * 2, 0, 180);
            g2.setColor(Tema.PRIMARIO);
            g2.setFont(Tema.subtitulo());
            int ancho = g2.getFontMetrics().stringWidth(modelo);
            g2.drawString(modelo, (w - ancho) / 2, h - 10);
            g2.dispose();
        }
    }
}
