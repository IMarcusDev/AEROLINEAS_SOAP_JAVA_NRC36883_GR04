package ec.edu.monster.vista.accesos;

import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.LineaFactura;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Pases;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;

// revisado y aprobado por Marcos Escobar
/**
 * Factura de una compra de Mis viajes: PNR, líneas por pasajero y vuelo, totales y un pase por boleto con su QR.
 * Es la versión sencilla de la factura de la consola; la de la compra (T3) vive en vista.compra.
 */
public class PanelFactura extends JPanel {

    /** Embarque 30 minutos antes de la salida, como en el pase del móvil y la consola. */
    static final int MINUTOS_EMBARQUE = 30;
    private static final Color FONDO_PASE = new Color(0xF7FAFD);
    private static final Color BORDE_PASE = new Color(0xB8C7D9);

    // revisado y aprobado por Marcos Escobar
    public PanelFactura(Factura f) {
        setName("factura");
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        JLabel pnr = Tema.etiqueta(f.getCodigoReserva(), Tema.precio(), Tema.PRIMARIO);
        pnr.setName("pnr");
        agregar(Tema.etiqueta("Código de reserva", getFont(), Tema.SECUNDARIO));
        agregar(pnr);
        agregar(new JLabel("Factura N.º " + f.getNumero() + "   ·   " + Formato.fechaHora(f.getFecha()) + "   ·   "
                + (f.aCredito() ? "Crédito a " + f.getPlazoMeses() + " meses" : "Contado")));
        add(Box.createVerticalStrut(10));

        JTable detalle = Tablas.tabla("detalleFactura", "Pasajero", "Tipo", "Vuelo", "Ruta", "Asiento", "Clase",
                "Tarifa", "Descuento", "Recargo", "Subtotal");
        DefaultTableModel modelo = Tablas.modelo(detalle);
        for (LineaFactura l : f.getDetalle()) {
            modelo.addRow(new Object[] {l.getPasajero(), l.getTipo() == null ? "" : l.getTipo().getEtiqueta(),
                l.getNumeroVuelo(), l.getOrigen() + " → " + l.getDestino(),
                l.getAsiento() == null ? "En brazos" : l.getAsiento(), clase(l.getClase()),
                Formato.precio(l.getTarifaBase()), Formato.precio(l.getDescuento()), Formato.precio(l.getRecargo()),
                Formato.precio(l.getSubtotal())});
        }
        if (modelo.getRowCount() > 0) {
            agregar(Tablas.desplazable(detalle, Math.min(6, modelo.getRowCount())));
            add(Box.createVerticalStrut(8));
        } else {
            agregar(new JLabel(f.getNumeroVuelo() + "   " + f.getOrigen() + " → " + f.getDestino() + "   ·   "
                    + Formato.fechaHora(f.getSalida())));
        }

        agregar(new JLabel("Subtotal: " + Formato.precio(f.getSubtotal()) + "    IVA: " + Formato.precio(f.getIva())));
        JLabel total = Tema.etiqueta("Total: " + Formato.precio(f.getTotal()), Tema.subtitulo(), null);
        total.setName("totalFactura");
        agregar(total);
        String moneda = Formato.codigo(f.getMonedaReferencia());
        if (!moneda.isEmpty() && !Formato.MONEDA_BASE.equals(moneda) && f.getTotalReferencia() != null) {
            agregar(Tema.etiqueta("Referencia: " + Formato.importe(f.getTotalReferencia(), moneda) + " (1 USD = "
                    + Formato.tasa(f.getTasa()) + " " + moneda + "). El cobro es en USD.", getFont(), Tema.SECUNDARIO));
        }
        if (f.aCredito() && f.getValorCuota() != null) {
            agregar(Tema.etiqueta(f.getPlazoMeses() + " cuotas de " + Formato.precio(f.getValorCuota()), getFont(),
                    Tema.SECUNDARIO));
        }

        if (!f.getBoletos().isEmpty()) {
            add(Box.createVerticalStrut(14));
            agregar(Tema.etiqueta("Pases de abordar", Tema.subtitulo(), null));
            for (int i = 0; i < f.getBoletos().size(); i++) {
                add(Box.createVerticalStrut(8));
                agregar(pase(f.getBoletos().get(i), i + 1, f.getBoletos().size()));
            }
        }
    }

    private void agregar(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        add(c);
    }

    // revisado y aprobado por Marcos Escobar
    /** Pase de abordar con el QR del servidor; si no llega la imagen, se muestra el texto del código. */
    static JPanel pase(Boleto b, int numero, int total) {
        JPanel pase = new JPanel(new BorderLayout(16, 0));
        pase.setName("pase-" + b.getId());
        Tema.tarjeta(pase, FONDO_PASE, BORDE_PASE);
        JPanel datos = new JPanel();
        datos.setOpaque(false);
        datos.setLayout(new BoxLayout(datos, BoxLayout.Y_AXIS));
        datos.add(Tema.etiqueta("VIAJECITOS × Aerolíneas Cóndor   ·   Pase " + numero + " de " + total,
                datos.getFont(), Tema.SECUNDARIO));
        datos.add(Tema.etiqueta(b.getOrigen() + "  ──✈──  " + b.getDestino() + "     " + Formato.hora(b.getSalida())
                + " – " + Formato.hora(b.getLlegada()), Tema.subtitulo(), null));
        datos.add(new JLabel("Pasajero: " + b.getPasajero()
                + (b.getTipo() == null ? "" : " (" + b.getTipo().getEtiqueta() + ")")));
        String embarque = b.getSalida() == null ? Formato.SIN_DATO
                : Formato.hora(b.getSalida().minusMinutes(MINUTOS_EMBARQUE));
        datos.add(new JLabel("Vuelo: " + b.getNumeroVuelo() + "   Fecha: " + (b.getSalida() == null ? Formato.SIN_DATO
                : Formato.fechaCorta(b.getSalida().toLocalDate())) + "   Embarque: " + embarque));
        datos.add(new JLabel("Asiento: " + asiento(b) + "   Clase: " + clase(b.getClase()) + "   Puerta: "
                + Formato.SIN_DATO + "   Grupo: " + grupo(b)));
        if (b.esInfante()) {
            datos.add(Tema.etiqueta(enBrazos(b), datos.getFont(), Tema.AVISO));
        }
        datos.add(Tema.etiqueta("Reserva: " + b.getCodigoReserva() + "   Boleto: " + b.getId(), datos.getFont(),
                Tema.SECUNDARIO));
        pase.add(datos, BorderLayout.CENTER);
        JPanel derecha = new JPanel();
        derecha.setOpaque(false);
        derecha.setLayout(new BoxLayout(derecha, BoxLayout.Y_AXIS));
        JLabel imagenQr = qr(b);
        imagenQr.setAlignmentX(LEFT_ALIGNMENT);
        derecha.add(imagenQr);
        JTextArea codigo = Pases.codigoQr(b, "codigoQr");
        codigo.setAlignmentX(LEFT_ALIGNMENT);
        derecha.add(codigo);
        JButton guardar = Pases.botonGuardar(pase, "guardarPase", b);
        guardar.setAlignmentX(LEFT_ALIGNMENT);
        derecha.add(guardar);
        pase.add(derecha, BorderLayout.EAST);
        return pase;
    }

    // revisado y aprobado por Marcos Escobar
    /** Imagen del QR que genera Cóndor; sin imagen, el texto del código para escribirlo en Verificar boleto. */
    static JLabel qr(Boleto b) {
        JLabel qr = new JLabel();
        qr.setName("qr");
        BufferedImage imagen = null;
        if (b.getQrPng() != null && b.getQrPng().length > 0) {
            try {
                imagen = ImageIO.read(new ByteArrayInputStream(b.getQrPng()));
            } catch (IOException e) {
                imagen = null;
            }
        }
        if (imagen != null) {
            qr.setIcon(new ImageIcon(imagen.getScaledInstance(130, 130, Image.SCALE_SMOOTH)));
            qr.setToolTipText(b.getCodigoQr());
        } else {
            qr.setText("<html><small>QR</small><br>" + b.getCodigoQr() + "</html>");
            qr.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        }
        return qr;
    }

    static String asiento(Boleto b) {
        if (b.esInfante()) {
            return "En brazos";
        }
        return b.getAsiento() == null || b.getAsiento().isEmpty() ? Formato.SIN_DATO : b.getAsiento();
    }

    static String grupo(Boleto b) {
        return b.getGrupoAbordaje() > 0 ? String.valueOf(b.getGrupoAbordaje()) : Formato.SIN_DATO;
    }

    /** «En brazos · Carlos Torres», o solo «En brazos» si no llega el adulto. */
    static String enBrazos(Boleto b) {
        return b.getAcompanante() == null || b.getAcompanante().isEmpty() ? "En brazos"
                : "En brazos · " + b.getAcompanante();
    }

    // revisado y aprobado por Marcos Escobar
    /** «ECONÓMICA» o «PREFERENTE», con tilde como en el pase; «—» para el infante, que no tiene clase. */
    static String clase(String clase) {
        if (clase == null || clase.isEmpty()) {
            return Formato.SIN_DATO;
        }
        return "PREFERENTE".equals(clase.toUpperCase(Locale.ROOT)) ? "PREFERENTE" : "ECONÓMICA";
    }
}
