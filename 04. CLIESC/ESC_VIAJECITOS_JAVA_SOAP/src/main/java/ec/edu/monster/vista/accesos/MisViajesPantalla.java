package ec.edu.monster.vista.accesos;

import ec.edu.monster.controlador.MisViajesControlador;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

// revisado y aprobado por Marcos Escobar
/**
 * Mis viajes, como en el móvil y la consola: las compras del cliente por código de reserva, separadas en
 * «Próximos» y «Pasados». Enter, doble clic o «Ver factura» abren la factura de la compra en la misma pantalla.
 */
public class MisViajesPantalla extends Pantalla {

    public static final String SIN_COMPRAS = "Aún no tiene compras";
    static final String[] COLUMNAS = {"Reserva", "Vuelo", "Ruta", "Salida", "Total", "Pago"};

    private final MisViajesControlador controlador;
    private final JPanel lista = new JPanel();
    private final JPanel contenido = new JPanel(new BorderLayout());

    // revisado y aprobado por Marcos Escobar
    public MisViajesPantalla(Contexto ctx) {
        super(ctx, "Mis viajes");
        controlador = app.crearMisViajesControlador();
        lista.setName("listaViajes");
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        lista.setOpaque(false);
        contenido.setOpaque(false);
        setContenido(contenido);
    }

    @Override
    public String clave() {
        return Claves.MIS_VIAJES;
    }

    @Override
    public boolean requiereSesion() {
        return true;
    }

    @Override
    public String motivoSesion() {
        return "Inicie sesión para ver sus viajes";
    }

    // revisado y aprobado por Marcos Escobar
    /** Cada vez que se abre consulta las compras, para incluir la recién pagada. */
    @Override
    public void alMostrar(Object parametro) {
        cargar();
    }

    private void cargar() {
        ejecutar(controlador::listar, r -> mostrarLista(r.getDatos()));
    }

    // revisado y aprobado por Marcos Escobar
    private void mostrarLista(MisViajesControlador.Viajes viajes) {
        lista.removeAll();
        if (viajes.vacio()) {
            JPanel vacio = new JPanel();
            vacio.setName("sinCompras");
            vacio.setLayout(new BoxLayout(vacio, BoxLayout.Y_AXIS));
            Tema.tarjeta(vacio, Tema.LATERAL, Tema.LATERAL);
            JLabel monstruo = new JLabel(Tema.imagen("monstruo_mike.png", 120));
            vacio.add(monstruo);
            vacio.add(Tema.etiqueta(SIN_COMPRAS, Tema.subtitulo(), Tema.SECUNDARIO));
            vacio.add(new JLabel("Sus compras aparecerán aquí con sus pases de abordar."));
            agregar(vacio);
        } else {
            seccion("Próximos", "proximos", viajes.getProximos());
            lista.add(Box.createVerticalStrut(12));
            seccion("Pasados", "pasados", viajes.getPasados());
        }
        mostrar(lista);
    }

    // revisado y aprobado por Marcos Escobar
    private void seccion(String titulo, String nombre, List<Factura> facturas) {
        agregar(Tema.etiqueta(titulo, Tema.subtitulo(), Tema.PRIMARIO));
        if (facturas.isEmpty()) {
            agregar(Tema.etiqueta("Sin viajes " + titulo.toLowerCase(java.util.Locale.ROOT), getFont(),
                    Tema.SECUNDARIO));
            return;
        }
        JTable tabla = Tablas.tabla(nombre, COLUMNAS);
        DefaultTableModel modelo = Tablas.modelo(tabla);
        for (Factura f : facturas) {
            modelo.addRow(new Object[] {f.getCodigoReserva(), f.getNumeroVuelo(), f.getOrigen() + " → " + f.getDestino(),
                Formato.fechaHora(f.getSalida()), Formato.precio(f.getTotal()),
                f.aCredito() ? "Crédito " + f.getPlazoMeses() + " m" : "Contado"});
        }
        JButton ver = new JButton("Ver factura");
        ver.setName("verFactura-" + nombre);
        ver.setMnemonic("proximos".equals(nombre) ? KeyEvent.VK_F : KeyEvent.VK_A);
        ver.setEnabled(false);
        Runnable abrir = () -> {
            int fila = tabla.getSelectedRow();
            if (fila >= 0) {
                abrirFactura(facturas.get(fila).getNumero());
            }
        };
        tabla.getSelectionModel().addListSelectionListener(e -> ver.setEnabled(tabla.getSelectedRow() >= 0));
        ver.addActionListener(e -> abrir.run());
        Tablas.alElegir(tabla, abrir);
        agregar(Tablas.desplazable(tabla, Math.min(6, facturas.size())));
        lista.add(Box.createVerticalStrut(6));
        agregar(Tablas.fila(ver));
    }

    // revisado y aprobado por Marcos Escobar
    private void abrirFactura(long numero) {
        ejecutar(() -> controlador.factura(numero), r -> {
            JPanel vista = new JPanel(new BorderLayout(0, 12));
            vista.setOpaque(false);
            JButton volver = new JButton("← Volver a Mis viajes");
            volver.setName("volverViajes");
            volver.setMnemonic(KeyEvent.VK_L);
            volver.addActionListener(e -> cargar());
            vista.add(Tablas.fila(volver), BorderLayout.NORTH);
            vista.add(new PanelFactura(r.getDatos()), BorderLayout.CENTER);
            mostrar(vista);
        });
    }

    private void agregar(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        lista.add(c);
    }

    private void mostrar(JComponent c) {
        contenido.removeAll();
        JScrollPane desplazable = new JScrollPane(c);
        desplazable.setBorder(BorderFactory.createEmptyBorder());
        desplazable.getVerticalScrollBar().setUnitIncrement(16);
        contenido.add(desplazable, BorderLayout.CENTER);
        contenido.revalidate();
        contenido.repaint();
    }
}
