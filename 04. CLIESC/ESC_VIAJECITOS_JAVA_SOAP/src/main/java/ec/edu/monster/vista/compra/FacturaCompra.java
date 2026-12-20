package ec.edu.monster.vista.compra;

import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Pases;
import ec.edu.monster.vista.base.Tema;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

// revisado y aprobado por Marcos Escobar
/**
 * Generar y Consultar Factura al terminar la compra, como FacturaView de la consola y FacturaActivity del móvil:
 * código de reserva, detalle con IVA, forma de pago con sus cuotas y un pase de abordar por pasajero y vuelo con
 * el QR, embarque 30 minutos antes de la salida, puerta «—», grupo de abordaje y «En brazos · adulto» en los
 * infantes. El contenido es un JPanel que las pruebas revisan sin monitor; la ventana solo se crea con pantalla.
 */
final class FacturaCompra {

    static final int MINUTOS_EMBARQUE = 30;
    static final String CELEBRACION = "¡Compra confirmada! Buen viaje.";
    private static final Color FONDO_PASE = new Color(0xF7FAFD);
    private static final Color BORDE_PASE = new Color(0xB8C7D9);
    private static final int LADO_QR = 150;

    private FacturaCompra() { }

    // revisado y aprobado por Marcos Escobar
    /** Arma el contenido y, si hay monitor, lo muestra en un JDialog sobre la ventana. Devuelve el contenido. */
    static JPanel abrir(Component padre, Factura factura, boolean celebrar) {
        JPanel contenido = contenido(factura, celebrar);
        if (GraphicsEnvironment.isHeadless()) {
            return contenido;
        }
        Window ventana = padre == null ? null : SwingUtilities.getWindowAncestor(padre);
        JDialog dialogo = new JDialog(ventana, "Factura N.º " + factura.getNumero() + " · "
                + factura.getCodigoReserva());
        JButton cerrar = new JButton("Cerrar");
        cerrar.setName("cerrarFactura");
        cerrar.addActionListener(e -> dialogo.dispose());
        JScrollPane desplazable = new JScrollPane(contenido);
        desplazable.setBorder(null);
        desplazable.getVerticalScrollBar().setUnitIncrement(16);
        JPanel raiz = new JPanel(new BorderLayout(0, 8));
        raiz.setBorder(Tema.margen(12));
        raiz.add(desplazable, BorderLayout.CENTER);
        raiz.add(ApoyoCompra.fila(0, cerrar), BorderLayout.SOUTH);
        dialogo.setContentPane(raiz);
        dialogo.getRootPane().setDefaultButton(cerrar);
        dialogo.setSize(new Dimension(880, 720));
        dialogo.setLocationRelativeTo(ventana);
        dialogo.setVisible(true);
        return contenido;
    }

    // revisado y aprobado por Marcos Escobar
    static JPanel contenido(Factura f, boolean celebrar) {
        JPanel p = new JPanel();
        p.setName("factura");
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        if (celebrar) {
            JLabel fiesta = Tema.etiqueta(CELEBRACION, Tema.subtitulo(), Tema.EXITO);
            fiesta.setName("celebracion");
            ImageIcon monstruo = Tema.imagen("monstruo_mike.png", 48);
            if (monstruo != null) {
                fiesta.setIcon(monstruo);
            }
            agregar(p, fiesta);
            agregar(p, Box.createVerticalStrut(8));
        }
        JPanel reserva = new JPanel();
        reserva.setLayout(new BoxLayout(reserva, BoxLayout.Y_AXIS));
        Tema.tarjeta(reserva, Tema.DESTACADO, Tema.BORDE_DESTACADO);
        reserva.add(Tema.etiqueta("Código de reserva", Tema.subtitulo(), Tema.SECUNDARIO));
        JLabel pnr = Tema.etiqueta(f.getCodigoReserva(), new Font(Font.MONOSPACED, Font.BOLD, 30), Tema.PRIMARIO);
        pnr.setName("pnr");
        reserva.add(pnr);
        JLabel numero = new JLabel("Factura N.º " + f.getNumero()
                + (f.getFecha() == null ? "" : " · " + Formato.fechaHora(f.getFecha())));
        numero.setName("numeroFactura");
        reserva.add(numero);
        agregar(p, ApoyoCompra.fila(0, reserva));
        agregar(p, Box.createVerticalStrut(10));

        agregar(p, Tema.etiqueta("Detalle de la compra", Tema.subtitulo(), null));
        JTable detalle = ApoyoCompra.tablaDetalle("detalleFactura");
        ApoyoCompra.llenarDetalle(detalle, f.getDetalle());
        agregar(p, ApoyoCompra.desplazable(detalle, 10));
        agregar(p, totales(f));
        String moneda = f.getMonedaReferencia();
        if (moneda != null && !moneda.isEmpty() && !Formato.MONEDA_BASE.equalsIgnoreCase(moneda)
                && f.getTotalReferencia() != null) {
            JLabel referencia = new JLabel("Moneda de referencia: " + Formato.importe(f.getTotalReferencia(), moneda)
                    + " · Tasa " + Formato.tasa(f.getTasa()) + " por USD");
            referencia.setName("referencia");
            agregar(p, referencia);
        }
        JLabel forma = new JLabel("Forma de pago: " + (f.aCredito() ? "A crédito en " + f.getPlazoMeses()
                + " cuotas · Cuota " + Formato.precio(f.getValorCuota()) : "Al contado"));
        forma.setName("formaPago");
        agregar(p, forma);
        if (f.aCredito() && !f.getCuotas().isEmpty()) {
            JTable cuotas = ApoyoCompra.tablaCuotas("cuotasFactura");
            ApoyoCompra.llenarCuotas(cuotas, f.getCuotas());
            agregar(p, ApoyoCompra.desplazable(cuotas, 12));
        }
        List<Boleto> boletos = f.getBoletos();
        if (!boletos.isEmpty()) {
            agregar(p, Box.createVerticalStrut(12));
            agregar(p, Tema.etiqueta("Pases de abordar", Tema.subtitulo(), null));
            for (int i = 0; i < boletos.size(); i++) {
                agregar(p, Box.createVerticalStrut(8));
                agregar(p, pase(boletos.get(i), i + 1, boletos.size()));
            }
        }
        return p;
    }

    private static JPanel totales(Factura f) {
        JPanel t = new JPanel(new GridLayout(3, 2, 12, 2));
        t.setName("totalesFactura");
        t.add(new JLabel("Subtotal"));
        t.add(new JLabel(Formato.precio(f.getSubtotal()), SwingConstants.RIGHT));
        t.add(new JLabel("IVA " + ApoyoCompra.porcentajeIva(f.getSubtotal(), f.getIva())));
        t.add(new JLabel(Formato.precio(f.getIva()), SwingConstants.RIGHT));
        t.add(Tema.etiqueta("Total", Tema.subtitulo(), null));
        JLabel total = Tema.etiqueta(Formato.precio(f.getTotal()), Tema.precio(), null);
        total.setHorizontalAlignment(SwingConstants.RIGHT);
        t.add(total);
        return ApoyoCompra.fila(0, t);
    }

    // revisado y aprobado por Marcos Escobar
    /** Pase de abordar con el talón separado por la línea perforada y el QR a la derecha. */
    static JPanel pase(Boleto b, int numero, int total) {
        JPanel pase = new JPanel(new BorderLayout(14, 0));
        pase.setName("pase-" + numero);
        pase.setBackground(FONDO_PASE);
        pase.setOpaque(true);
        pase.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE_PASE, 2, true),
                Tema.margen(12)));

        JPanel datos = new JPanel();
        datos.setOpaque(false);
        datos.setLayout(new BoxLayout(datos, BoxLayout.Y_AXIS));
        datos.add(Tema.etiqueta("VIAJECITOS × Aerolíneas Cóndor   ·   Pase " + numero + " de " + total,
                Tema.subtitulo(), Tema.PRIMARIO));
        datos.add(Box.createVerticalStrut(6));
        datos.add(Tema.etiqueta(b.getOrigen() + "   ──────✈──────   " + b.getDestino(),
                new Font(Font.SANS_SERIF, Font.BOLD, 20), null));
        datos.add(Tema.etiqueta(Formato.hora(b.getSalida()) + "  →  " + Formato.hora(b.getLlegada()),
                datos.getFont(), Tema.SECUNDARIO));
        datos.add(Box.createVerticalStrut(6));
        datos.add(new JLabel("Pasajero: " + texto(b.getPasajero())
                + (b.getTipo() == null ? "" : "  ·  " + b.getTipo().getEtiqueta())));
        String asiento = b.esInfante() ? "En brazos" : texto(b.getAsiento());
        String embarque = b.getSalida() == null ? Formato.SIN_DATO
                : Formato.hora(b.getSalida().minusMinutes(MINUTOS_EMBARQUE));
        datos.add(new JLabel("Vuelo: " + texto(b.getNumeroVuelo()) + "   Fecha: " + (b.getSalida() == null
                ? Formato.SIN_DATO : Formato.fechaCorta(b.getSalida().toLocalDate())) + "   Embarque: " + embarque));
        JLabel asientoClase = new JLabel("Asiento: " + asiento + "   Clase: " + clase(b.getClase())
                + "   Puerta: " + Formato.SIN_DATO + "   Grupo: "
                + (b.getGrupoAbordaje() > 0 ? String.valueOf(b.getGrupoAbordaje()) : Formato.SIN_DATO));
        asientoClase.setName("asiento-" + numero);
        datos.add(asientoClase);
        if (b.esInfante() && b.getAcompanante() != null && !b.getAcompanante().isEmpty()) {
            JLabel brazos = Tema.etiqueta("En brazos · " + b.getAcompanante(), datos.getFont().deriveFont(Font.BOLD),
                    Tema.AVISO);
            brazos.setName("enBrazos-" + numero);
            datos.add(brazos);
        }
        datos.add(Box.createVerticalStrut(6));
        datos.add(new Perforada());
        datos.add(Box.createVerticalStrut(6));
        datos.add(new JLabel("Reserva: " + texto(b.getCodigoReserva()) + "   Boleto: " + b.getId()));
        for (Component c : datos.getComponents()) {
            if (c instanceof JComponent) {
                ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
            }
        }
        pase.add(datos, BorderLayout.CENTER);
        JPanel derecha = new JPanel();
        derecha.setOpaque(false);
        derecha.setLayout(new BoxLayout(derecha, BoxLayout.Y_AXIS));
        JLabel imagenQr = qr(b, numero);
        imagenQr.setAlignmentX(Component.LEFT_ALIGNMENT);
        derecha.add(imagenQr);
        JTextArea codigo = Pases.codigoQr(b, "codigoQr-" + numero);
        codigo.setAlignmentX(Component.LEFT_ALIGNMENT);
        derecha.add(codigo);
        JButton guardar = Pases.botonGuardar(pase, "guardarPase-" + numero, b);
        guardar.setAlignmentX(Component.LEFT_ALIGNMENT);
        derecha.add(guardar);
        pase.add(derecha, BorderLayout.EAST);
        return pase;
    }

    // revisado y aprobado por Marcos Escobar
    /** Imagen PNG del QR que envía el servidor; sin imagen, el texto del código para escribirlo en Verificar. */
    private static JLabel qr(Boleto b, int numero) {
        JLabel l = new JLabel();
        l.setName("qr-" + numero);
        l.setVerticalAlignment(SwingConstants.TOP);
        Image imagen = imagenQr(b.getQrPng());
        if (imagen != null) {
            l.setIcon(new ImageIcon(imagen));
            l.setToolTipText(b.getCodigoQr());
            l.getAccessibleContext().setAccessibleName("Código QR del boleto " + b.getId());
        } else {
            l.setText("<html><div style='width:150px'>QR: " + texto(b.getCodigoQr()) + "</div></html>");
            l.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        }
        return l;
    }

    static Image imagenQr(byte[] png) {
        if (png == null || png.length == 0) {
            return null;
        }
        try {
            BufferedImage original = ImageIO.read(new ByteArrayInputStream(png));
            return original == null ? null : original.getScaledInstance(LADO_QR, LADO_QR, Image.SCALE_SMOOTH);
        } catch (IOException e) {
            return null;
        }
    }

    /** «ECONÓMICA» o «PREFERENTE»; vacío para el infante, que no tiene clase. */
    static String clase(String clase) {
        if (clase == null || clase.isEmpty()) {
            return Formato.SIN_DATO;
        }
        return "PREFERENTE".equals(clase.toUpperCase(Locale.ROOT)) ? "PREFERENTE" : "ECONÓMICA";
    }

    private static String texto(String valor) {
        return valor == null || valor.isEmpty() ? Formato.SIN_DATO : valor;
    }

    private static void agregar(JPanel p, Component c) {
        if (c instanceof JComponent) {
            ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        p.add(c);
    }

    /** Línea perforada del talón. */
    private static final class Perforada extends JComponent {
        Perforada() {
            setPreferredSize(new Dimension(360, 6));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(BORDE_PASE);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[] {6f, 4f}, 0f));
            g2.drawLine(0, getHeight() / 2, getWidth(), getHeight() / 2);
            g2.dispose();
        }
    }
}
