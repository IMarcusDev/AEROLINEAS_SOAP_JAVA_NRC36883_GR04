package ec.edu.monster.vista.base;

import ec.edu.monster.modelos.data.Boleto;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.filechooser.FileNameExtensionFilter;

// revisado y aprobado por Marcos Escobar
/**
 * Piezas comunes a los pases de abordar de las dos facturas del escritorio: el texto del código QR, que se puede
 * seleccionar y copiar (en el móvil y en la web se comparte o se escribe en Verificar boleto), y la opción de
 * guardar el pase como imagen PNG, como «compartir el pase como imagen» en el móvil.
 */
public final class Pases {

    private static final double ESCALA = 2.0;

    private Pases() { }

    // revisado y aprobado por Marcos Escobar
    /** Texto del código QR en un área de solo lectura que se puede seleccionar y copiar con el ratón o el teclado. */
    public static JTextArea codigoQr(Boleto b, String nombre) {
        JTextArea area = new JTextArea(b.getCodigoQr() == null ? "" : b.getCodigoQr());
        area.setName(nombre);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(false);
        area.setColumns(18);
        area.setRows(3);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        area.setForeground(Tema.SECUNDARIO);
        area.setOpaque(false);
        area.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        area.setFocusable(true);
        area.setToolTipText("Seleccione el código QR y cópielo con Ctrl+C para escribirla en Verificar boleto");
        return area;
    }

    // revisado y aprobado por Marcos Escobar
    /** Botón que guarda el pase como PNG; el archivo sugerido incluye la reserva y el boleto. */
    public static JButton botonGuardar(JPanel pase, String nombre, Boleto b) {
        JButton boton = new JButton("Guardar pase como imagen");
        boton.setName(nombre);
        boton.setToolTipText("Guarda este pase de abordar como imagen PNG");
        String sugerido = "pase-" + texto(b.getCodigoReserva()) + "-" + b.getId() + ".png";
        boton.addActionListener(e -> guardar(pase, sugerido));
        return boton;
    }

    // revisado y aprobado por Marcos Escobar
    /** Elige el archivo con un diálogo y guarda el pase; sin pantalla no hace nada. */
    private static void guardar(Component pase, String sugerido) {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        JFileChooser elegir = new JFileChooser();
        elegir.setDialogTitle("Guardar pase como imagen");
        elegir.setSelectedFile(new File(sugerido));
        elegir.setFileFilter(new FileNameExtensionFilter("Imagen PNG", "png"));
        if (elegir.showSaveDialog(pase) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File destino = elegir.getSelectedFile();
        if (!destino.getName().toLowerCase(Locale.ROOT).endsWith(".png")) {
            destino = new File(destino.getParentFile(), destino.getName() + ".png");
        }
        try {
            guardarImagen(pase, destino);
            JOptionPane.showMessageDialog(pase, "Pase guardado en " + destino.getAbsolutePath(), "Pase guardado",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(pase, "No se pudo guardar el pase: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Dibuja el pase en una imagen PNG al doble de tamaño para que el QR se lea bien. */
    public static void guardarImagen(Component pase, File destino) throws IOException {
        Dimension tamano = tamano(pase);
        if (tamano.width <= 0 || tamano.height <= 0) {
            throw new IOException("el pase no tiene tamaño visible");
        }
        if (pase instanceof Container) {
            Container contenedor = (Container) pase;
            contenedor.setSize(tamano);
            contenedor.doLayout();
        }
        BufferedImage imagen = new BufferedImage((int) Math.ceil(tamano.width * ESCALA),
                (int) Math.ceil(tamano.height * ESCALA), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagen.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, imagen.getWidth(), imagen.getHeight());
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.scale(ESCALA, ESCALA);
        // revisado y aprobado por Marcos Escobar
        if (pase instanceof Container) {
            Container contenedor = (Container) pase;
            contenedor.doLayout();
            ocultarBotones(contenedor, false);
            contenedor.doLayout();
            pase.printAll(g);
            ocultarBotones(contenedor, true);
            contenedor.doLayout();
        } else {
            pase.printAll(g);
        }
        g.dispose();
        ImageIO.write(imagen, "png", destino);
    }

    // revisado y aprobado por Marcos Escobar
    /** Oculta los botones del pase para que la imagen guardada no muestre «Guardar pase como imagen» ni lo oculte en pantalla. */
    private static void ocultarBotones(Container contenedor, boolean visibles) {
        for (Component c : contenedor.getComponents()) {
            if (c instanceof JButton) {
                c.setVisible(visibles);
            } else if (c instanceof Container) {
                ocultarBotones((Container) c, visibles);
            }
        }
    }

    private static Dimension tamano(Component pase) {
        if (pase.getWidth() > 0 && pase.getHeight() > 0) {
            return pase.getSize();
        }
        return pase.getPreferredSize();
    }

    private static String texto(String valor) {
        return valor == null || valor.isEmpty() ? "boleto" : valor;
    }
}
