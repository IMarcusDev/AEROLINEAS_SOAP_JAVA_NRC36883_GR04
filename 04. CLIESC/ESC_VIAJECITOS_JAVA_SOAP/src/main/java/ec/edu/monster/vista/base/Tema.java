package ec.edu.monster.vista.base;

import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.border.Border;
import java.awt.Image;

// revisado y aprobado por Marcos Escobar
/** Colores, letras e imágenes comunes de las pantallas, con los mismos tonos de estado que el móvil y la consola. */
public final class Tema {

    public static final Color PRIMARIO = new Color(0x0B5394);
    public static final Color ERROR = new Color(0xC62828);
    public static final Color EXITO = new Color(0x2E7D32);
    public static final Color AVISO = new Color(0x9A6700);
    public static final Color SECUNDARIO = new Color(0x5F6B7A);
    public static final Color DESTACADO = new Color(0xFFF4D6);
    public static final Color BORDE_DESTACADO = new Color(0xE0A800);
    public static final Color LATERAL = new Color(0xEEF3F8);

    private Tema() { }

    public static Font titulo() {
        return new Font(Font.SANS_SERIF, Font.BOLD, 22);
    }

    public static Font subtitulo() {
        return new Font(Font.SANS_SERIF, Font.BOLD, 15);
    }

    /**
     * Precios con números tabulares, como en el móvil, pero en letra proporcional: la monoespaciada separa la coma
     * decimal del importe («$977 , 55»).
     */
    public static Font precio() {
        return new Font(Font.SANS_SERIF, Font.BOLD, 18);
    }

    public static JLabel etiqueta(String texto, Font letra, Color color) {
        JLabel l = new JLabel(texto);
        l.setFont(letra);
        if (color != null) {
            l.setForeground(color);
        }
        return l;
    }

    public static Border margen(int px) {
        return BorderFactory.createEmptyBorder(px, px, px, px);
    }

    public static void tarjeta(JComponent c, Color fondo, Color borde) {
        c.setOpaque(true);
        c.setBackground(fondo);
        c.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(borde, 2, true), margen(12)));
    }

    // revisado y aprobado por Marcos Escobar
    /** Imagen de src/main/resources/img escalada al alto pedido; null si no se encuentra. */
    public static ImageIcon imagen(String nombre, int alto) {
        try (InputStream entrada = Tema.class.getResourceAsStream("/img/" + nombre)) {
            if (entrada == null) {
                return null;
            }
            BufferedImage original = ImageIO.read(entrada);
            if (original == null) {
                return null;
            }
            int ancho = Math.max(1, original.getWidth() * alto / original.getHeight());
            return new ImageIcon(original.getScaledInstance(ancho, alto, Image.SCALE_SMOOTH));
        } catch (IOException e) {
            return null;
        }
    }
}
