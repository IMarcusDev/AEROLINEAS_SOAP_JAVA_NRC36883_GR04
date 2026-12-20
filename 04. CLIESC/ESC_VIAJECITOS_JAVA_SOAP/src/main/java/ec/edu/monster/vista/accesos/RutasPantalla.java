package ec.edu.monster.vista.accesos;

import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.controlador.RutasControlador;
import ec.edu.monster.controlador.RutasLogica;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.ComparacionRutas;
import ec.edu.monster.modelos.data.Ruta;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Formulario;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.SolicitudRuta;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;

// revisado y aprobado por Marcos Escobar
/**
 * Rutas entre ciudades, como en la consola: compara la duración del vuelo directo con las alternativas por
 * carretera de OSRM, en una tabla que marca la «Más corta» y la «Más rápida». Buscar vuelos la abre con una
 * SolicitudRuta para llenar las ciudades y calcular de inmediato.
 */
public class RutasPantalla extends Pantalla {

    private final RutasControlador controlador;
    private final BusquedaControlador busqueda;
    private final JComboBox<Ciudad> origen = new JComboBox<>();
    private final JComboBox<Ciudad> destino = new JComboBox<>();
    private final JButton calcular = new JButton("Calcular ruta");
    private final JPanel resultado = new JPanel();

    // revisado y aprobado por Marcos Escobar
    public RutasPantalla(Contexto ctx) {
        super(ctx, "Rutas");
        controlador = app.crearRutasControlador();
        busqueda = app.crearBusquedaControlador();
        origen.setName("origen");
        destino.setName("destino");
        origen.setRenderer(new Tablas.RenderCiudad());
        destino.setRenderer(new Tablas.RenderCiudad());
        calcular.setName("calcular");
        calcular.setMnemonic(KeyEvent.VK_L);
        calcular.addActionListener(e -> calcular());
        resultado.setName("resultadoRuta");
        resultado.setOpaque(false);
        resultado.setLayout(new BoxLayout(resultado, BoxLayout.Y_AXIS));

        JPanel contenido = new JPanel(new BorderLayout(0, 14));
        contenido.setOpaque(false);
        contenido.add(new Formulario()
                .fila(etiquetaPara("Origen", 'O', origen), origen)
                .fila(etiquetaPara("Destino", 'D', destino), destino)
                .fila(calcular), BorderLayout.NORTH);
        contenido.add(resultado, BorderLayout.CENTER);
        setContenido(contenido);
    }

    @Override
    public String clave() {
        return Claves.RUTAS;
    }

    @Override
    public JButton botonPorOmision() {
        return calcular;
    }

    // revisado y aprobado por Marcos Escobar
    /** Carga las ciudades la primera vez; con una SolicitudRuta elige origen y destino y calcula la ruta. */
    @Override
    public void alMostrar(Object parametro) {
        SolicitudRuta solicitud = parametro instanceof SolicitudRuta ? (SolicitudRuta) parametro : null;
        if (origen.getItemCount() == 0) {
            ejecutar(busqueda::ciudades, r -> {
                llenarCiudades(r.getDatos());
                aplicar(solicitud);
            });
        } else {
            aplicar(solicitud);
        }
    }

    // revisado y aprobado por Marcos Escobar
    private void llenarCiudades(List<Ciudad> lista) {
        origen.setModel(new DefaultComboBoxModel<>(lista.toArray(new Ciudad[0])));
        destino.setModel(new DefaultComboBoxModel<>(lista.toArray(new Ciudad[0])));
        origen.setSelectedIndex(-1);
        destino.setSelectedIndex(-1);
        elegir(origen, "UIO");
    }

    private void aplicar(SolicitudRuta solicitud) {
        if (solicitud == null) {
            return;
        }
        elegir(origen, solicitud.origen());
        elegir(destino, solicitud.destino());
        calcular();
    }

    private static void elegir(JComboBox<Ciudad> combo, String codigo) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getCodigo().equalsIgnoreCase(codigo)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Las ciudades iguales o sin ubicación se rechazan sin llamar al servidor ni a OSRM. */
    private void calcular() {
        limpiarResultado();
        Ciudad o = (Ciudad) origen.getSelectedItem();
        Ciudad d = (Ciudad) destino.getSelectedItem();
        String error = RutasControlador.validar(o, d);
        if (error != null) {
            mostrarError(error);
            return;
        }
        ejecutar(() -> controlador.comparar(o, d), r -> mostrarComparacion(r.getDatos()));
    }

    // revisado y aprobado por Marcos Escobar
    private void mostrarComparacion(ComparacionRutas c) {
        agregar(Tema.etiqueta(Tablas.ciudad(c.getOrigen()) + "  →  " + Tablas.ciudad(c.getDestino()),
                Tema.subtitulo(), null));
        agregar(Tema.etiqueta(Formato.distancia(c.getDistanciaRectaKm()) + " en línea recta", getFont(),
                Tema.SECUNDARIO));
        Ruta resaltada = c.rutaResaltada();
        JLabel avion = new JLabel("✈ En avión: " + (c.hayVuelo() ? Formato.duracion(c.getMinutosVuelo())
                : "Sin vuelo directo"));
        avion.setName("duracionVuelo");
        agregar(avion);
        JLabel carretera = new JLabel("▬ Por carretera: " + (resaltada == null ? Formato.SIN_DATO
                : Formato.duracion(RutasLogica.minutos(resaltada.getDuracionS())) + " · "
                + Formato.distancia(resaltada.getDistanciaM() / 1000)));
        carretera.setName("duracionCarretera");
        agregar(carretera);
        if (resaltada != null && c.hayVuelo()) {
            long diferencia = RutasLogica.minutos(resaltada.getDuracionS()) - c.getMinutosVuelo();
            if (diferencia > 0) {
                JLabel ahorro = Tema.etiqueta("El avión ahorra " + Formato.duracion(diferencia), getFont(), Tema.EXITO);
                ahorro.setName("ahorro");
                agregar(ahorro);
            }
        }
        if (c.getErrorRuta() != null || c.getRutas() == null || c.getRutas().getRutas().isEmpty()) {
            mostrarError(c.getErrorRuta() == null ? RutasLogica.SIN_RUTA : c.getErrorRuta());
        } else {
            agregar(Tema.etiqueta("Alternativas por carretera", Tema.subtitulo(), null));
            JTable tabla = Tablas.tabla("rutas", Tablas.COLUMNAS_RUTAS);
            Tablas.llenarRutas(tabla, c.getRutas());
            agregar(Tablas.desplazable(tabla, tabla.getRowCount()));
        }
        resultado.revalidate();
        resultado.repaint();
    }

    private void agregar(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        resultado.add(c);
    }

    private void limpiarResultado() {
        resultado.removeAll();
        resultado.revalidate();
        resultado.repaint();
    }
}
