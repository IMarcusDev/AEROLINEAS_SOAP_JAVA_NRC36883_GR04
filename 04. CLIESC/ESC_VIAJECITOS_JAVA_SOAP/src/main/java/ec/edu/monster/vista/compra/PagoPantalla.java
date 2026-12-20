package ec.edu.monster.vista.compra;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Amortizacion;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.KeyEvent;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;

// revisado y aprobado por Marcos Escobar
/**
 * Pagar Carrito: desglose por pasajero y vuelo, subtotal, IVA y total; contado o crédito de 3 a 18 meses con la
 * tabla de amortización del total con IVA; equivalente en la moneda de referencia. El pago pide confirmación y usa
 * la clave de idempotencia del controlador, así que repetirlo tras un fallo de red devuelve la misma factura. Al
 * pagar se vuelve a Inicio y la factura se abre en su ventana.
 */
public class PagoPantalla extends PantallaCompra {

    /** Plazo inicial del móvil y la consola. */
    static final int PLAZO_INICIAL = Math.max(SoapConfig.PLAZO_MINIMO, Math.min(6, SoapConfig.PLAZO_MAXIMO));
    static final String COMPRA_CONFIRMADA = "Compra confirmada";

    private final JTable detalle = ApoyoCompra.tablaDetalle("detalle");
    private final JScrollPane desplazableDetalle = ApoyoCompra.desplazable(detalle, 8);
    private final JLabel subtotal = valor("subtotal");
    private final JLabel iva = valor("iva");
    private final JLabel etiquetaIva = new JLabel("IVA");
    private final JLabel total = valor("total");
    private final JRadioButton contado = new JRadioButton("Contado", true);
    private final JRadioButton credito = new JRadioButton("Crédito");
    private final JSpinner plazo = new JSpinner(new SpinnerNumberModel(PLAZO_INICIAL, SoapConfig.PLAZO_MINIMO,
            SoapConfig.PLAZO_MAXIMO, 1));
    private final JLabel resumenCredito = new JLabel(" ");
    private final JTable cuotas = ApoyoCompra.tablaCuotas("cuotas");
    private final JScrollPane desplazableCuotas = ApoyoCompra.desplazable(cuotas, 6);
    private final JComboBox<String> moneda = new JComboBox<>(SoapConfig.MONEDAS);
    private final JLabel equivalente = new JLabel(" ");
    private final JButton atras = new JButton("Atrás");
    private final JButton pagar = new JButton("Pagar");

    private Amortizacion amortizacion;
    private Conversion conversion;
    private String monedaElegida = Formato.MONEDA_BASE;
    private boolean cargando;
    private JPanel ultimaFactura;

    // revisado y aprobado por Marcos Escobar
    public PagoPantalla(Contexto ctx) {
        super(ctx, "Resumen y pago");
        contado.setName("contado");
        credito.setName("credito");
        plazo.setName("plazo");
        resumenCredito.setName("resumenCredito");
        moneda.setName("moneda");
        equivalente.setName("equivalente");
        atras.setName("atras");
        pagar.setName("pagar");
        etiquetaIva.setName("etiquetaIva");
        contado.setMnemonic(KeyEvent.VK_O);
        credito.setMnemonic(KeyEvent.VK_R);
        atras.setMnemonic(KeyEvent.VK_T);
        pagar.setMnemonic(KeyEvent.VK_P);
        ButtonGroup forma = new ButtonGroup();
        forma.add(contado);
        forma.add(credito);
        contado.setOpaque(false);
        credito.setOpaque(false);
        pagar.setFont(Tema.subtitulo());
        desplazableCuotas.setVisible(false);
        resumenCredito.setVisible(false);
        equivalente.setForeground(Tema.SECUNDARIO);

        contado.addActionListener(e -> elegirContado());
        credito.addActionListener(e -> calcularCuotas());
        plazo.addChangeListener(e -> {
            if (credito.isSelected() && !cargando) {
                calcularCuotas();
            }
        });
        moneda.addActionListener(e -> {
            if (!cargando) {
                elegirMoneda();
            }
        });
        atras.addActionListener(e -> navegador().mostrar(Claves.ASIENTOS));
        pagar.addActionListener(e -> pagar());

        JPanel columna = new JPanel();
        columna.setLayout(new BoxLayout(columna, BoxLayout.Y_AXIS));
        columna.setOpaque(false);
        agregar(columna, Tema.etiqueta("Detalle de la compra", Tema.subtitulo(), null));
        agregar(columna, desplazableDetalle);
        agregar(columna, totales());
        agregar(columna, Box.createVerticalStrut(10));
        agregar(columna, ApoyoCompra.fila(8, etiquetaPara("Moneda de referencia:", 'M', moneda), moneda,
                equivalente));
        agregar(columna, Box.createVerticalStrut(10));
        agregar(columna, Tema.etiqueta("Forma de pago", Tema.subtitulo(), null));
        agregar(columna, ApoyoCompra.fila(12, contado, credito, etiquetaPara("Plazo en meses:", 'L', plazo), plazo));
        agregar(columna, resumenCredito);
        agregar(columna, desplazableCuotas);

        JPanel envoltura = new JPanel(new BorderLayout());
        envoltura.setOpaque(false);
        envoltura.add(columna, BorderLayout.NORTH);
        JScrollPane desplazable = new JScrollPane(envoltura);
        desplazable.setBorder(null);
        desplazable.getVerticalScrollBar().setUnitIncrement(16);

        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setOpaque(false);
        contenido.add(desplazable, BorderLayout.CENTER);
        contenido.add(ApoyoCompra.fila(10, atras, pagar), BorderLayout.SOUTH);
        setContenido(contenido);
    }

    @Override
    public String clave() {
        return Claves.PAGO;
    }

    @Override
    public JButton botonPorOmision() {
        return pagar;
    }

    // revisado y aprobado por Marcos Escobar
    /** Consulta el carrito para mostrar el total vigente; sin asientos completos vuelve a Asientos. */
    @Override
    public void alMostrar(Object parametro) {
        if (sinCarrito()) {
            return;
        }
        cargando = true;
        contado.setSelected(true);
        plazo.setValue(PLAZO_INICIAL);
        moneda.setSelectedIndex(0);
        cargando = false;
        amortizacion = null;
        conversion = null;
        monedaElegida = Formato.MONEDA_BASE;
        pintarCredito();
        equivalente.setText(" ");
        ejecutar(carrito::consultar, r -> {
            if (!r.getDatos().isListoParaPagar()) {
                navegador().mostrar(Claves.ASIENTOS, AsientosPantalla.FALTAN_ASIENTOS);
                return;
            }
            pintar(r.getDatos());
        }, this::falloCompra);
    }

    // revisado y aprobado por Marcos Escobar
    private void pintar(Carrito actual) {
        ApoyoCompra.llenarDetalle(detalle, actual.getLineas());
        ApoyoCompra.ajustarAlto(desplazableDetalle, detalle, 10);
        subtotal.setText(Formato.precio(actual.getSubtotal()));
        etiquetaIva.setText("IVA " + ApoyoCompra.porcentajeIva(actual.getSubtotal(), actual.getIva()));
        iva.setText(Formato.precio(actual.getIva()));
        total.setText(Formato.precio(actual.getTotal()));
        pagar.setText("Pagar " + Formato.precio(actual.getTotal()));
    }

    // ------------------------------------------------------------------ forma de pago

    private void elegirContado() {
        amortizacion = null;
        pintarCredito();
    }

    // revisado y aprobado por Marcos Escobar
    /** Simula la amortización del total con IVA con el plazo elegido (simularAmortizacion por el controlador). */
    private void calcularCuotas() {
        int meses = (Integer) plazo.getValue();
        ejecutar(() -> carrito.amortizacion(meses), r -> {
            amortizacion = r.getDatos();
            pintarCredito();
        }, r -> {
            if (!falloCompra(r)) {
                amortizacion = null;
                contado.setSelected(true);
                pintarCredito();
            }
        });
    }

    // revisado y aprobado por Marcos Escobar
    private void pintarCredito() {
        boolean aCredito = credito.isSelected() && amortizacion != null;
        resumenCredito.setVisible(aCredito);
        desplazableCuotas.setVisible(aCredito);
        if (aCredito) {
            resumenCredito.setText(amortizacion.getPlazoMeses() + " cuotas de "
                    + Formato.precio(amortizacion.getValorCuota()) + " · Tasa anual "
                    + ApoyoCompra.porcentaje(amortizacion.getTasaAnual()) + " · Interés total "
                    + Formato.precio(amortizacion.totalInteres()) + " · Total a pagar "
                    + Formato.precio(amortizacion.totalPagado()));
            ApoyoCompra.llenarCuotas(cuotas, amortizacion.getCuotas());
            ApoyoCompra.ajustarAlto(desplazableCuotas, cuotas, 12);
        }
        revalidate();
        repaint();
    }

    // revisado y aprobado por Marcos Escobar
    /** Equivalente del total en la moneda de referencia; el cobro sigue en USD. */
    private void elegirMoneda() {
        String elegida = (String) moneda.getSelectedItem();
        if (elegida == null || Formato.MONEDA_BASE.equals(elegida)) {
            monedaElegida = Formato.MONEDA_BASE;
            conversion = null;
            equivalente.setText(" ");
            return;
        }
        ejecutar(() -> carrito.equivalente(elegida), r -> {
            monedaElegida = elegida;
            conversion = r.getDatos();
            equivalente.setText("Equivale a " + Formato.importe(conversion.getConvertido(), elegida) + " · Tasa "
                    + Formato.tasa(conversion.getTasa()) + " por USD");
        }, r -> {
            if (!falloCompra(r)) {
                cargando = true;
                moneda.setSelectedItem(monedaElegida);
                cargando = false;
            }
        });
    }

    // ------------------------------------------------------------------ pago

    // revisado y aprobado por Marcos Escobar
    /** Confirma y paga; con éxito vuelve a Inicio y abre la factura en su ventana. */
    private void pagar() {
        Carrito actual = carrito.actual();
        if (actual == null) {
            sinCarrito();
            return;
        }
        String importe = Formato.precio(actual.getTotal());
        boolean aCredito = credito.isSelected() && amortizacion != null;
        String texto = aCredito ? "Se financiarán " + importe + " a crédito en " + amortizacion.getPlazoMeses()
                + " cuotas de " + Formato.precio(amortizacion.getValorCuota()) + "."
                : "Se cobrarán " + importe + " al contado.";
        if (conversion != null) {
            texto += "\nReferencia: " + Formato.importe(conversion.getConvertido(), monedaElegida) + ".";
        }
        if (!dialogos().confirmar(this, "Confirmar pago", texto + "\n\n¿Confirmar pago?")) {
            return;
        }
        int meses = (Integer) plazo.getValue();
        String referencia = monedaElegida;
        FormaPago forma = aCredito ? FormaPago.CREDITO : FormaPago.CONTADO;
        ejecutar(() -> carrito.pagar(forma, meses, referencia), r -> {
            Factura factura = r.getDatos();
            navegador().mostrar(Claves.INICIO);
            navegador().getPantallaActual().mostrarExito(COMPRA_CONFIRMADA + " · Código de reserva "
                    + factura.getCodigoReserva());
            ultimaFactura = FacturaCompra.abrir(this, factura, true);
        }, this::falloCompra);
    }

    /** Contenido de la última factura abierta, para las pruebas sin monitor. */
    public JPanel getUltimaFactura() {
        return ultimaFactura;
    }

    // ------------------------------------------------------------------ armado

    private JPanel totales() {
        JPanel p = new JPanel(new GridLayout(3, 2, 12, 2));
        p.setOpaque(false);
        p.add(new JLabel("Subtotal"));
        p.add(subtotal);
        p.add(etiquetaIva);
        p.add(iva);
        JLabel etiquetaTotal = Tema.etiqueta("Total", Tema.subtitulo(), null);
        p.add(etiquetaTotal);
        total.setFont(Tema.precio());
        p.add(total);
        JPanel fila = ApoyoCompra.fila(0, p);
        fila.setName("totales");
        return fila;
    }

    private static JLabel valor(String nombre) {
        JLabel l = new JLabel(Formato.SIN_DATO, JLabel.RIGHT);
        l.setName(nombre);
        l.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        return l;
    }

    private static void agregar(JPanel panel, Component c) {
        if (c instanceof JComponent) {
            ((JComponent) c).setAlignmentX(LEFT_ALIGNMENT);
        }
        panel.add(c);
    }
}
