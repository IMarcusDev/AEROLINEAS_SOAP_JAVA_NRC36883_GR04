package ec.edu.monster.vista.compra;

import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.SeleccionAsientos;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sugerencia;
import ec.edu.monster.modelos.data.Tramo;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.Timer;

// revisado y aprobado por Marcos Escobar
/**
 * Seleccionar Asiento y Retener Asientos. Una pestaña por vuelo con el mapa en botones; se elige el pasajero y
 * luego el asiento (o se escribe su código). El mapa cambia al instante y, cuando cada pasajero con asiento tiene
 * uno en ese vuelo, la lista completa se envía al servidor, que inicia la retención de 10 minutos. Si el servidor
 * la rechaza, la selección vuelve a la última confirmada con su mensaje, como SeleccionAsientos en el móvil.
 * «Extender» aparece en los últimos tres minutos si la reserva no se extendió antes.
 */
public class AsientosPantalla extends PantallaCompra {

    static final String FALTAN_ASIENTOS = "Asigne un asiento a cada pasajero";
    static final String RESERVA_EXTENDIDA = "Se extendió su reserva 10 minutos";
    /** «Extender» aparece en los últimos tres minutos, como en el móvil y la consola. */
    static final long SEGUNDOS_EXTENDER = 180;

    private final JTabbedPane pestanas = new JTabbedPane();
    private final List<JPanel> contenedores = new ArrayList<>();
    private final JPanel pasajeros = new JPanel();
    private final JTextField codigo = new JTextField(5);
    private final JButton elegir = new JButton("Elegir");
    private final JButton sugerir = new JButton("Sugerir asientos juntos");
    private final JButton sugerirPreferente = new JButton("Sugerir con preferente");
    private final JButton extender = new JButton("Extender reserva");
    private final JButton atras = new JButton("Atrás");
    private final JButton continuar = new JButton("Continuar al pago");
    private final JLabel aviso = new JLabel(" ");
    private final JLabel instruccion = new JLabel(" ");
    private final Map<Integer, SeleccionAsientos> selecciones = new HashMap<>();
    private final Timer reloj = new Timer(1000, e -> actualizarExtender());

    private List<Pasajero> sentados = new ArrayList<>();
    private Set<Integer> conInfante = new HashSet<>();
    private List<Tramo> tramos = new ArrayList<>();
    private int indice;
    private boolean armando;
    private MapaAsientosPanel mapaVisible;

    // revisado y aprobado por Marcos Escobar
    public AsientosPantalla(Contexto ctx) {
        super(ctx, "Asientos");
        pestanas.setName("tramos");
        codigo.setName("codigoAsiento");
        elegir.setName("elegirAsiento");
        sugerir.setName("sugerir");
        sugerirPreferente.setName("sugerirPreferente");
        extender.setName("extender");
        atras.setName("atras");
        continuar.setName("continuar");
        aviso.setName("avisoSugerencia");
        instruccion.setName("instruccion");
        sugerir.setMnemonic(KeyEvent.VK_S);
        sugerirPreferente.setMnemonic(KeyEvent.VK_P);
        extender.setMnemonic(KeyEvent.VK_E);
        atras.setMnemonic(KeyEvent.VK_T);
        continuar.setMnemonic(KeyEvent.VK_C);
        codigo.setToolTipText("Código del asiento, por ejemplo 7A");
        extender.setVisible(false);
        aviso.setForeground(Tema.AVISO);

        elegir.addActionListener(e -> escribirCodigo());
        enterPulsa(elegir, codigo);
        sugerir.addActionListener(e -> sugerir(false));
        sugerirPreferente.addActionListener(e -> sugerir(true));
        extender.addActionListener(e -> extender());
        atras.addActionListener(e -> navegador().mostrar(Claves.PASAJEROS));
        continuar.addActionListener(e -> continuar());
        pestanas.addChangeListener(e -> cambiarTramo());

        pasajeros.setLayout(new BoxLayout(pasajeros, BoxLayout.Y_AXIS));
        pasajeros.setOpaque(false);
        JPanel lateral = new JPanel();
        lateral.setLayout(new BoxLayout(lateral, BoxLayout.Y_AXIS));
        lateral.setOpaque(false);
        lateral.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));
        agregar(lateral, Tema.etiqueta("Pasajeros", Tema.subtitulo(), null));
        agregar(lateral, pasajeros);
        agregar(lateral, Box.createVerticalStrut(8));
        agregar(lateral, instruccion);
        JLabel etiquetaCodigo = etiquetaPara("Asiento:", 'A', codigo);
        agregar(lateral, ApoyoCompra.fila(6, etiquetaCodigo, codigo, elegir));
        agregar(lateral, Box.createVerticalStrut(8));
        agregar(lateral, ApoyoCompra.fila(0, sugerir));
        agregar(lateral, ApoyoCompra.fila(0, sugerirPreferente));
        agregar(lateral, aviso);
        agregar(lateral, Box.createVerticalStrut(8));
        agregar(lateral, ApoyoCompra.fila(0, extender));
        agregar(lateral, Box.createVerticalStrut(12));
        agregar(lateral, leyenda());

        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setOpaque(false);
        contenido.add(pestanas, BorderLayout.CENTER);
        contenido.add(lateral, BorderLayout.EAST);
        contenido.add(ApoyoCompra.fila(10, atras, continuar), BorderLayout.SOUTH);
        setContenido(contenido);
    }

    @Override
    public String clave() {
        return Claves.ASIENTOS;
    }

    @Override
    public JButton botonPorOmision() {
        return continuar;
    }

    // revisado y aprobado por Marcos Escobar
    /** El parámetro es un mensaje para mostrar al terminar de cargar (por ejemplo, el de Pago o Pasajeros). */
    @Override
    public void alMostrar(Object parametro) {
        if (sinCarrito()) {
            return;
        }
        Carrito actual = carrito.actual();
        sentados = actual.pasajerosConAsiento();
        conInfante = new HashSet<>(actual.adultosConInfante());
        tramos = actual.getTramos();
        selecciones.clear();
        aviso.setText(" ");
        armando = true;
        pestanas.removeAll();
        contenedores.clear();
        for (int i = 0; i < tramos.size(); i++) {
            Vuelo v = tramos.get(i).getVuelo();
            JPanel contenedor = new JPanel(new BorderLayout());
            contenedor.setOpaque(false);
            contenedores.add(contenedor);
            pestanas.addTab("Vuelo " + (i + 1) + " · " + v.getNumero() + " " + v.getOrigen() + " → " + v.getDestino(),
                    contenedor);
        }
        indice = primerTramoIncompleto(actual);
        pestanas.setSelectedIndex(indice);
        armando = false;
        String mensaje = parametro instanceof String ? (String) parametro : null;
        cargarMapa(tramos.get(indice).getVuelo().getId(), mensaje, FALTAN_ASIENTOS.equals(mensaje));
    }

    private int primerTramoIncompleto(Carrito actual) {
        for (int i = 0; i < actual.getTramos().size(); i++) {
            if (actual.getTramos().get(i).getAsignaciones().size() < sentados.size()) {
                return i;
            }
        }
        return 0;
    }

    @Override
    public void addNotify() {
        super.addNotify();
        reloj.start();
    }

    @Override
    public void removeNotify() {
        reloj.stop();
        super.removeNotify();
    }

    // ------------------------------------------------------------------ mapa

    // revisado y aprobado por Marcos Escobar
    /**
     * Pide el mapa del vuelo y conserva lo ya confirmado. El mensaje se muestra al terminar, como error o como
     * éxito, porque Pantalla borra el mensaje anterior al responder el servidor.
     */
    private void cargarMapa(int idVuelo, String mensaje, boolean esError) {
        ejecutar(() -> carrito.mapa(idVuelo), r -> {
            SeleccionAsientos anterior = selecciones.get(idVuelo);
            Map<Integer, String> confirmadas = anterior != null ? anterior.confirmadas() : delCarrito(idVuelo);
            SeleccionAsientos seleccion = new SeleccionAsientos(r.getDatos(), sentados, conInfante, confirmadas);
            if (anterior != null) {
                seleccion.activar(anterior.getActivo());
            }
            selecciones.put(idVuelo, seleccion);
            pintar();
            if (mensaje != null && esError) {
                mostrarError(mensaje);
            } else if (mensaje != null) {
                mostrarExito(mensaje);
            }
        }, this::falloCompra);
    }

    private Map<Integer, String> delCarrito(int idVuelo) {
        Carrito actual = carrito.actual();
        Tramo tramo = actual == null ? null : actual.tramo(idVuelo);
        return tramo == null ? new HashMap<>() : tramo.getAsignaciones();
    }

    private void cambiarTramo() {
        if (armando || pestanas.getSelectedIndex() < 0 || pestanas.getSelectedIndex() == indice) {
            return;
        }
        if (isProcesando()) {
            pestanas.setSelectedIndex(indice);
            return;
        }
        indice = pestanas.getSelectedIndex();
        aviso.setText(" ");
        int id = tramos.get(indice).getVuelo().getId();
        if (selecciones.containsKey(id)) {
            pintar();
        } else {
            cargarMapa(id, null, false);
        }
    }

    private SeleccionAsientos seleccion() {
        return tramos.isEmpty() ? null : selecciones.get(tramos.get(indice).getVuelo().getId());
    }

    // revisado y aprobado por Marcos Escobar
    /** Redibuja el mapa del vuelo visible, la lista de pasajeros y «Extender». */
    private void pintar() {
        SeleccionAsientos s = seleccion();
        if (s == null) {
            return;
        }
        Vuelo vuelo = tramos.get(indice).getVuelo();
        MapaAvion mapa = s.getMapa();
        mapaVisible = new MapaAsientosPanel(mapa, s.actuales(), s.confirmadas(), s.getActivo(), this::tocar);
        JPanel envoltura = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        envoltura.setOpaque(false);
        envoltura.add(mapaVisible);
        JScrollPane desplazable = new JScrollPane(envoltura);
        desplazable.setBorder(null);
        desplazable.getVerticalScrollBar().setUnitIncrement(16);
        JLabel encabezado = new JLabel(vuelo.getNumero() + " · " + ciudad(vuelo.getOrigen()) + " → "
                + ciudad(vuelo.getDestino()) + " · " + Formato.fechaCorta(vuelo.getSalida().toLocalDate()) + " "
                + Formato.hora(vuelo.getSalida()) + (mapa.getModelo() == null ? "" : " · " + mapa.getModelo()));
        encabezado.setName("vuelo");
        encabezado.setBorder(BorderFactory.createEmptyBorder(6, 4, 6, 4));
        JPanel contenedor = contenedores.get(indice);
        contenedor.removeAll();
        contenedor.add(encabezado, BorderLayout.NORTH);
        contenedor.add(desplazable, BorderLayout.CENTER);
        contenedor.revalidate();
        contenedor.repaint();
        pintarPasajeros(s);
        actualizarExtender();
    }

    // revisado y aprobado por Marcos Escobar
    /** Un botón por pasajero con su asiento y estado; el pulsado pasa a ser el que elige. */
    private void pintarPasajeros(SeleccionAsientos s) {
        pasajeros.removeAll();
        ButtonGroup grupo = new ButtonGroup();
        for (Pasajero p : sentados) {
            String asiento = s.actuales().get(p.getNumero());
            boolean confirmado = asiento != null && Objects.equals(asiento, s.confirmadas().get(p.getNumero()));
            String estado = asiento == null ? "Sin asiento" : confirmado ? "Retenido" : "Por enviar";
            JToggleButton b = new JToggleButton("<html><b>" + p.getNumero() + ".</b> " + escapar(p.getNombres())
                    + (conInfante.contains(p.getNumero()) ? " <i>(con infante)</i>" : "") + "<br>"
                    + p.getTipo().getEtiqueta() + " · " + (asiento == null ? Formato.SIN_DATO : asiento) + " · "
                    + estado + "</html>");
            b.setName("pasajero-" + p.getNumero());
            b.setHorizontalAlignment(JToggleButton.LEFT);
            b.setSelected(p.getNumero() == s.getActivo());
            b.setForeground(asiento == null ? Tema.SECUNDARIO : confirmado ? Tema.EXITO : Tema.AVISO);
            b.setAlignmentX(LEFT_ALIGNMENT);
            if (p.getNumero() <= 9) {
                b.setMnemonic(KeyEvent.VK_0 + p.getNumero());
            }
            int numero = p.getNumero();
            b.addActionListener(e -> {
                s.activar(numero);
                pintar();
            });
            grupo.add(b);
            pasajeros.add(b);
            pasajeros.add(Box.createVerticalStrut(4));
        }
        pasajeros.revalidate();
        pasajeros.repaint();
        if (s.completa() && !s.pendiente()) {
            instruccion.setText("Todos tienen asiento en este vuelo");
            instruccion.setForeground(Tema.EXITO);
        } else {
            Pasajero activo = pasajero(s.getActivo());
            instruccion.setText("Elija el asiento de " + (activo == null ? "" : activo.getNombres()));
            instruccion.setForeground(Color.DARK_GRAY);
        }
    }

    // ------------------------------------------------------------------ acciones

    private void escribirCodigo() {
        String texto = codigo.getText().trim().toUpperCase(Locale.ROOT).replace(" ", "");
        if (texto.isEmpty()) {
            mostrarError("Ingrese el código del asiento");
            return;
        }
        codigo.setText("");
        tocar(texto);
    }

    // revisado y aprobado por Marcos Escobar
    /** Toque o código escrito: rechazo local con su mensaje, cambio parcial o envío de la lista completa. */
    private void tocar(String codigoAsiento) {
        SeleccionAsientos s = seleccion();
        if (s == null || isProcesando()) {
            return;
        }
        SeleccionAsientos.Cambio cambio = s.tocar(codigoAsiento);
        pintar();
        switch (cambio.getTipo()) {
            case RECHAZADO:
                mostrarError(cambio.getMensaje());
                break;
            case ENVIAR:
                enviar(tramos.get(indice).getVuelo().getId(), s);
                break;
            default:
                limpiarMensaje();
                break;
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Envía la asignación completa del vuelo; si el servidor la rechaza, revierte y recarga el mapa real. */
    private void enviar(int idVuelo, SeleccionAsientos s) {
        Map<Integer, String> enviadas = new HashMap<>(s.actuales());
        ejecutar(() -> carrito.asignar(idVuelo, enviadas), r -> {
            Tramo tramo = r.getDatos().tramo(idVuelo);
            s.confirmar(tramo == null ? enviadas : tramo.getAsignaciones());
            pintar();
            List<String> codigos = new ArrayList<>();
            for (Pasajero p : sentados) {
                String c = s.confirmadas().get(p.getNumero());
                if (c != null) {
                    codigos.add(c);
                }
            }
            mostrarExito("Asientos retenidos: " + String.join(", ", codigos));
        }, r -> {
            if (r.isSesionExpirada() || CarritoControlador.RESERVA_VENCIDA.equals(r.getMensaje())
                    || CarritoControlador.SIN_CARRITO.equals(r.getMensaje())) {
                falloCompra(r);
                return;
            }
            s.revertir();
            pintar();
            cargarMapa(idVuelo, r.getMensaje(), true);
        });
    }

    // revisado y aprobado por Marcos Escobar
    private void sugerir(boolean preferente) {
        SeleccionAsientos s = seleccion();
        if (s == null) {
            return;
        }
        int idVuelo = tramos.get(indice).getVuelo().getId();
        ejecutar(() -> carrito.sugerir(idVuelo, preferente), r -> {
            Sugerencia sugerencia = r.getDatos();
            String texto = sugerencia.getAviso();
            aviso.setText(texto == null || texto.isEmpty() ? " " : texto);
            SeleccionAsientos.Cambio cambio = s.aplicar(sugerencia.getAsignaciones());
            pintar();
            if (cambio.getTipo() == SeleccionAsientos.Tipo.ENVIAR) {
                enviar(idVuelo, s);
            }
        }, this::falloCompra);
    }

    private void extender() {
        ejecutar(carrito::extender, r -> {
            actualizarExtender();
            mostrarExito(RESERVA_EXTENDIDA);
        }, this::falloCompra);
    }

    // revisado y aprobado por Marcos Escobar
    /** «Extender» solo en los últimos tres minutos y si la reserva no se extendió antes. */
    boolean puedeExtender() {
        Carrito actual = carrito.actual();
        long restantes = carrito.segundosRestantes();
        return actual != null && !actual.isExtendido() && restantes > 0 && restantes <= SEGUNDOS_EXTENDER;
    }

    private void actualizarExtender() {
        boolean visible = puedeExtender();
        if (extender.isVisible() != visible) {
            extender.setVisible(visible);
            revalidate();
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Solo se pasa al pago si el servidor ya retiene un asiento para cada pasajero en cada vuelo. */
    private void continuar() {
        Carrito actual = carrito.actual();
        if (actual == null) {
            ApoyoCompra.alInicio(navegador(), CarritoControlador.RESERVA_VENCIDA);
            return;
        }
        for (int i = 0; i < actual.getTramos().size(); i++) {
            if (actual.getTramos().get(i).getAsignaciones().size() < sentados.size()) {
                if (i != indice) {
                    pestanas.setSelectedIndex(i);
                }
                mostrarError(FALTAN_ASIENTOS);
                return;
            }
        }
        navegador().mostrar(Claves.PAGO);
    }

    // ------------------------------------------------------------------ apoyo

    private Pasajero pasajero(int numero) {
        for (Pasajero p : sentados) {
            if (p.getNumero() == numero) {
                return p;
            }
        }
        return null;
    }

    /** «UIO Quito» con el nombre de la ciudad si está en el catálogo. */
    private String ciudad(String codigoCiudad) {
        Ciudad c = app.getCatalogo().ciudad(codigoCiudad);
        return c == null ? codigoCiudad : codigoCiudad + " " + c.getNombre();
    }

    /** Mapa visible, para las pruebas. */
    MapaAsientosPanel getMapa() {
        return mapaVisible;
    }

    private static void agregar(JPanel panel, Component c) {
        if (c instanceof JComponent) {
            ((JComponent) c).setAlignmentX(LEFT_ALIGNMENT);
        }
        panel.add(c);
    }

    private static String escapar(String texto) {
        return texto == null ? "" : texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // revisado y aprobado por Marcos Escobar
    /** Leyenda de colores del mapa. */
    private static JPanel leyenda() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setName("leyenda");
        p.add(Tema.etiqueta("Leyenda", Tema.subtitulo(), null));
        p.add(muestra(MapaAsientosPanel.LIBRE, " ", "Libre (económica)"));
        p.add(muestra(MapaAsientosPanel.PREFERENTE, " ", "Libre (preferente, con recargo)"));
        p.add(muestra(MapaAsientosPanel.OCUPADO, "×", "Ocupado"));
        p.add(muestra(MapaAsientosPanel.RETENIDO, "R", "Retenido por otro cliente"));
        p.add(muestra(MapaAsientosPanel.CONFIRMADO, "1", "Pasajero, asiento retenido"));
        p.add(muestra(MapaAsientosPanel.POR_ENVIAR, "1", "Pasajero, por enviar"));
        p.add(new JLabel(MapaAsientosPanel.ALA + "  Fila sobre el ala"));
        p.add(Tema.etiqueta(MapaAsientosPanel.SALIDA + "  Salida de emergencia", p.getFont(), Tema.ERROR));
        return p;
    }

    private static JPanel muestra(Color color, String texto, String descripcion) {
        JLabel chip = new JLabel(texto, JLabel.CENTER);
        chip.setOpaque(true);
        chip.setBackground(color);
        chip.setForeground(color.equals(MapaAsientosPanel.CONFIRMADO) || color.equals(MapaAsientosPanel.POR_ENVIAR)
                ? Color.WHITE : Color.DARK_GRAY);
        chip.setPreferredSize(new Dimension(24, 20));
        return ApoyoCompra.fila(6, chip, new JLabel(descripcion));
    }
}
