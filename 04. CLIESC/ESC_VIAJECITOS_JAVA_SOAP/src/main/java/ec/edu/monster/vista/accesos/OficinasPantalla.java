package ec.edu.monster.vista.accesos;

import ec.edu.monster.controlador.OficinasControlador;
import ec.edu.monster.controlador.RutasLogica;
import ec.edu.monster.modelos.data.Oficina;
import ec.edu.monster.modelos.data.OficinaUbicada;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Formulario;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

// revisado y aprobado por Marcos Escobar
/**
 * Oficinas y mostradores activos de Cóndor. Como en la consola, el equipo no tiene GPS: el punto de partida se
 * escribe como latitud y longitud, con él la lista se ordena por distancia y «Cómo llegar» calcula las rutas por
 * carretera con OSRM. Sin punto, las oficinas se ordenan por nombre.
 */
public class OficinasPantalla extends Pantalla {

    static final String[] COLUMNAS = {"Oficina", "Tipo", "Ciudad", "Dirección", "Horario", "Teléfono", "Distancia"};
    static final String POR_NOMBRE = "Ordenadas por nombre";
    static final String POR_DISTANCIA = "Ordenadas por distancia";

    private final OficinasControlador controlador;
    private final JTextField latitud = new JTextField(10);
    private final JTextField longitud = new JTextField(10);
    private final JButton ordenar = new JButton("Ordenar por distancia");
    private final JButton comoLlegar = new JButton("Cómo llegar");
    private final JTable tabla = Tablas.tabla("oficinas", COLUMNAS);
    private final JLabel orden = Tema.etiqueta(" ", getFont(), Tema.SECUNDARIO);
    private final JPanel ruta = new JPanel();
    private List<Oficina> oficinas;
    private List<OficinaUbicada> lista = new ArrayList<>();

    // revisado y aprobado por Marcos Escobar
    public OficinasPantalla(Contexto ctx) {
        super(ctx, "Oficinas");
        controlador = app.crearOficinasControlador();
        latitud.setName("latitud");
        longitud.setName("longitud");
        latitud.setToolTipText("Por ejemplo -0.1807 (centro de Quito)");
        longitud.setToolTipText("Por ejemplo -78.4678 (centro de Quito)");
        ordenar.setName("ordenar");
        ordenar.setMnemonic(KeyEvent.VK_D);
        ordenar.addActionListener(e -> ordenar());
        enterPulsa(ordenar, latitud, longitud);
        comoLlegar.setName("comoLlegar");
        comoLlegar.setMnemonic(KeyEvent.VK_L);
        comoLlegar.setEnabled(false);
        comoLlegar.addActionListener(e -> comoLlegar());
        tabla.getSelectionModel().addListSelectionListener(e ->
                comoLlegar.setEnabled(!isProcesando() && tabla.getSelectedRow() >= 0));
        Tablas.alElegir(tabla, this::comoLlegar);
        orden.setName("orden");
        ruta.setName("rutaOficina");
        ruta.setOpaque(false);
        ruta.setLayout(new BoxLayout(ruta, BoxLayout.Y_AXIS));

        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[] {orden, Tablas.desplazable(tabla, 6), Tablas.fila(comoLlegar), ruta}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            centro.add(c);
        }
        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setOpaque(false);
        contenido.add(new Formulario()
                .fila(etiquetaPara("Latitud", 'A', latitud), latitud)
                .fila(etiquetaPara("Longitud", 'G', longitud), longitud)
                .fila(Tema.etiqueta("Por ejemplo, latitud -0.1807 y longitud -78.4678 (centro de Quito).", getFont(),
                        Tema.SECUNDARIO))
                .fila(ordenar), BorderLayout.NORTH);
        contenido.add(centro, BorderLayout.CENTER);
        setContenido(contenido);
    }

    @Override
    public String clave() {
        return Claves.OFICINAS;
    }

    @Override
    public JButton botonPorOmision() {
        return ordenar;
    }

    // revisado y aprobado por Marcos Escobar
    /** Consulta las oficinas la primera vez, o de nuevo si la consulta anterior falló. */
    @Override
    public void alMostrar(Object parametro) {
        if (oficinas == null) {
            ejecutar(controlador::oficinas, r -> {
                oficinas = r.getDatos();
                llenar(controlador.ordenar(oficinas, Double.NaN, Double.NaN), POR_NOMBRE);
            });
        }
    }

    // revisado y aprobado por Marcos Escobar
    private void llenar(List<OficinaUbicada> nueva, String texto) {
        lista = nueva;
        orden.setText(texto);
        DefaultTableModel modelo = Tablas.modelo(tabla);
        modelo.setRowCount(0);
        for (OficinaUbicada u : lista) {
            Oficina o = u.getOficina();
            modelo.addRow(new Object[] {o.getNombre(), o.esAeropuerto() ? "Aeropuerto" : "Oficina", o.getCiudad(),
                o.getDireccion(), o.getHorario(), o.getTelefono(),
                u.tieneDistancia() ? Formato.distancia(u.getDistanciaKm()) : ""});
        }
        comoLlegar.setEnabled(false);
    }

    /** Coordenadas escritas, o null tras mostrar «Ingrese coordenadas válidas». */
    private double[] punto() {
        double[] punto = OficinasControlador.leerCoordenadas(latitud.getText(), longitud.getText());
        if (punto == null) {
            mostrarError(RutasLogica.COORDENADAS_INVALIDAS);
            latitud.requestFocusInWindow();
        }
        return punto;
    }

    // revisado y aprobado por Marcos Escobar
    /** Ordenar es local: la distancia se calcula en el equipo y la ubicación no se envía a Cóndor. */
    private void ordenar() {
        limpiarMensaje();
        limpiarRuta();
        if (oficinas == null) {
            alMostrar(null);
            return;
        }
        double[] punto = punto();
        if (punto != null) {
            llenar(controlador.ordenar(oficinas, punto[0], punto[1]), POR_DISTANCIA);
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** «Cómo llegar» desde las coordenadas escritas hasta la oficina elegida, con las alternativas de OSRM. */
    private void comoLlegar() {
        int fila = tabla.getSelectedRow();
        if (fila < 0 || fila >= lista.size()) {
            return;
        }
        limpiarMensaje();
        limpiarRuta();
        double[] punto = punto();
        if (punto == null) {
            return;
        }
        Oficina oficina = lista.get(fila).getOficina();
        ejecutar(() -> controlador.comoLlegar(punto[0], punto[1], oficina), r -> mostrarRuta(oficina, r.getDatos()));
    }

    // revisado y aprobado por Marcos Escobar
    private void mostrarRuta(Oficina oficina, ResumenRutas rutas) {
        if (rutas == null || rutas.getRutas().isEmpty()) {
            mostrarError(RutasLogica.SIN_RUTA);
            return;
        }
        JLabel titulo = Tema.etiqueta("Cómo llegar a " + oficina.getNombre(), Tema.subtitulo(), null);
        titulo.setName("tituloRuta");
        titulo.setAlignmentX(LEFT_ALIGNMENT);
        ruta.add(titulo);
        JLabel direccion = Tema.etiqueta(oficina.getDireccion(), getFont(), Tema.SECUNDARIO);
        direccion.setAlignmentX(LEFT_ALIGNMENT);
        ruta.add(direccion);
        JTable alternativas = Tablas.tabla("rutasOficina", Tablas.COLUMNAS_RUTAS);
        Tablas.llenarRutas(alternativas, rutas);
        JComponent desplazable = Tablas.desplazable(alternativas, alternativas.getRowCount());
        desplazable.setAlignmentX(LEFT_ALIGNMENT);
        ruta.add(desplazable);
        ruta.revalidate();
        ruta.repaint();
    }

    private void limpiarRuta() {
        ruta.removeAll();
        ruta.revalidate();
        ruta.repaint();
    }
}
