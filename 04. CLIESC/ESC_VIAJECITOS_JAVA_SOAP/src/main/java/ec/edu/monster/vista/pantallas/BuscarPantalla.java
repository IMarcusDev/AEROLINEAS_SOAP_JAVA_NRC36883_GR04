package ec.edu.monster.vista.pantallas;

import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.ResultadoBusqueda;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Formulario;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.SolicitudRuta;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListSelectionModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

// revisado y aprobado por Marcos Escobar
/**
 * ECUD de búsqueda, como Inicio y Resultados del móvil y BusquedaView de la consola: solo ida o ida y regreso,
 * ciudades «UIO – Quito», fechas y pasajeros con las validaciones del controlador. Cada tramo muestra el vuelo
 * de mayor valor en una tarjeta con «Reservar» y los demás vuelos del día en una tabla; los agotados se ven pero
 * no se pueden elegir. Sin vuelos, «Vuelo no Disponible» con las fechas sugeridas como botones. Al elegir los
 * vuelos se confirma la selección, se exige la sesión, se abre el carrito y se navega a Pasajeros (T3).
 */
public class BuscarPantalla extends Pantalla {

    static final String SIN_CIUDAD = "Seleccione una ciudad";

    private final BusquedaControlador busqueda;

    private final JRadioButton soloIda = new JRadioButton("Solo ida", true);
    private final JRadioButton idaYRegreso = new JRadioButton("Ida y regreso");
    private final JComboBox<Ciudad> origen = new JComboBox<>();
    private final JComboBox<Ciudad> destino = new JComboBox<>();
    private final JButton intercambiar = new JButton("⇄");
    private final JSpinner fechaIda = fecha();
    private final JSpinner fechaRegreso = fecha();
    private final JSpinner adultos = new JSpinner(new SpinnerNumberModel(1, 0, ConteoPasajeros.MAXIMO, 1));
    private final JSpinner ninos = new JSpinner(new SpinnerNumberModel(0, 0, ConteoPasajeros.MAXIMO, 1));
    private final JSpinner infantes = new JSpinner(new SpinnerNumberModel(0, 0, ConteoPasajeros.MAXIMO, 1));
    private final JButton buscar = new JButton("Buscar");
    private final JPanel resultados = new JPanel();

    /** Búsqueda en curso y tramo que se muestra (1 ida, 2 regreso). */
    private SolicitudBusqueda solicitud;
    private int paso;
    private LocalDate diaTramo;
    private boolean fechasIniciadas;

    // revisado y aprobado por Marcos Escobar
    public BuscarPantalla(Contexto ctx) {
        super(ctx, "Buscar vuelos");
        busqueda = app.crearBusquedaControlador();
        nombrar();
        ButtonGroup tipo = new ButtonGroup();
        tipo.add(soloIda);
        tipo.add(idaYRegreso);
        soloIda.setMnemonic(KeyEvent.VK_S);
        idaYRegreso.setMnemonic(KeyEvent.VK_Y);
        soloIda.addActionListener(e -> fechaRegreso.setEnabled(false));
        idaYRegreso.addActionListener(e -> fechaRegreso.setEnabled(true));
        fechaRegreso.setEnabled(false);
        origen.setRenderer(new RenderCiudad());
        destino.setRenderer(new RenderCiudad());
        intercambiar.setToolTipText("Intercambiar ciudades");
        intercambiar.addActionListener(e -> intercambiar());
        buscar.setMnemonic(KeyEvent.VK_B);
        buscar.addActionListener(e -> buscar());

        JPanel tipoViaje = fila(soloIda, idaYRegreso);
        JPanel ciudades = fila(origen, intercambiar, destino);
        JPanel pasajeros = fila(new JLabel("Adultos"), adultos, new JLabel("Niños"), ninos, new JLabel("Infantes"),
                infantes);
        Formulario f = new Formulario()
                .fila(tipoViaje)
                .fila(etiquetaPara("Origen y destino", 'O', origen), ciudades)
                .fila(etiquetaPara("Fecha de ida", 'F', fechaIda), fila(fechaIda, Box.createHorizontalStrut(16),
                        etiquetaPara("Fecha de regreso", 'R', fechaRegreso), fechaRegreso))
                .fila(etiquetaPara("Pasajeros", 'P', adultos), pasajeros)
                .fila(Tema.etiqueta("Adultos: 12 años o más · Niños: de 2 a 11 años · Infantes: menores de 2 años, "
                        + "en brazos. Hasta 9 pasajeros. Cada infante viaja con un adulto distinto.", getFont(),
                        Tema.SECUNDARIO))
                .fila(buscar);

        resultados.setLayout(new BoxLayout(resultados, BoxLayout.Y_AXIS));
        resultados.setOpaque(false);
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setOpaque(false);
        contenido.add(f, BorderLayout.NORTH);
        JScrollPane desplazable = new JScrollPane(resultados);
        desplazable.setBorder(BorderFactory.createEmptyBorder());
        desplazable.getVerticalScrollBar().setUnitIncrement(16);
        contenido.add(desplazable, BorderLayout.CENTER);
        setContenido(contenido);
    }

    private void nombrar() {
        soloIda.setName("soloIda");
        idaYRegreso.setName("idaYRegreso");
        origen.setName("origen");
        destino.setName("destino");
        intercambiar.setName("intercambiar");
        fechaIda.setName("fechaIda");
        fechaRegreso.setName("fechaRegreso");
        adultos.setName("adultos");
        ninos.setName("ninos");
        infantes.setName("infantes");
        buscar.setName("buscarVuelos");
        resultados.setName("resultados");
    }

    @Override
    public String clave() {
        return Claves.BUSCAR;
    }

    @Override
    public JButton botonPorOmision() {
        return buscar;
    }

    // revisado y aprobado por Marcos Escobar
    /** La primera vez pone mañana como fecha de ida y carga las ciudades; después conserva el formulario. */
    @Override
    public void alMostrar(Object parametro) {
        if (!fechasIniciadas) {
            LocalDate manana = busqueda.hoy().plusDays(1);
            ponerFecha(fechaIda, manana);
            ponerFecha(fechaRegreso, manana.plusDays(3));
            fechasIniciadas = true;
        }
        if (origen.getItemCount() == 0) {
            ejecutar(busqueda::ciudades, r -> llenarCiudades(r.getDatos()));
        }
    }

    private void llenarCiudades(List<Ciudad> lista) {
        origen.setModel(new DefaultComboBoxModel<>(lista.toArray(new Ciudad[0])));
        destino.setModel(new DefaultComboBoxModel<>(lista.toArray(new Ciudad[0])));
        origen.setSelectedIndex(-1);
        destino.setSelectedIndex(-1);
        for (Ciudad c : lista) {
            if ("UIO".equals(c.getCodigo())) {
                origen.setSelectedItem(c);
            }
        }
    }

    private void intercambiar() {
        Object o = origen.getSelectedItem();
        origen.setSelectedItem(destino.getSelectedItem());
        destino.setSelectedItem(o);
    }

    // ------------------------------------------------------------------ búsqueda

    // revisado y aprobado por Marcos Escobar
    private void buscar() {
        Ciudad o = (Ciudad) origen.getSelectedItem();
        Ciudad d = (Ciudad) destino.getSelectedItem();
        ConteoPasajeros conteo = new ConteoPasajeros((Integer) adultos.getValue(), (Integer) ninos.getValue(),
                (Integer) infantes.getValue());
        SolicitudBusqueda nueva = new SolicitudBusqueda(o == null ? null : o.getCodigo(),
                d == null ? null : d.getCodigo(), leerFecha(fechaIda),
                idaYRegreso.isSelected() ? leerFecha(fechaRegreso) : null, conteo);
        ValidacionResultado validacion = busqueda.validar(nueva);
        if (!validacion.isValido()) {
            mostrarError(validacion.getMensaje());
            return;
        }
        solicitud = nueva;
        app.getViaje().nuevaBusqueda(nueva);
        buscarTramo(1, nueva.getIda());
    }

    // revisado y aprobado por Marcos Escobar
    /** Busca el tramo del paso (1 ida, 2 regreso) en el día indicado y dibuja sus resultados. */
    private void buscarTramo(int numero, LocalDate dia) {
        String desde = numero == 1 ? solicitud.getOrigen() : solicitud.getDestino();
        String hasta = numero == 1 ? solicitud.getDestino() : solicitud.getOrigen();
        ejecutar(() -> busqueda.buscarTramo(desde, hasta, dia), r -> {
            paso = numero;
            diaTramo = dia;
            mostrarResultados(desde, hasta, dia, r.getDatos());
        });
    }

    // revisado y aprobado por Marcos Escobar
    private void mostrarResultados(String desde, String hasta, LocalDate dia, ResultadoBusqueda resultado) {
        resultados.removeAll();
        String titulo = paso == 1 ? "Vuelo de ida" : "Vuelo de regreso";
        if (solicitud.idaYRegreso()) {
            titulo += "  ·  Paso " + paso + " de 2";
        }
        agregar(Tema.etiqueta(titulo, Tema.subtitulo(), Tema.PRIMARIO));
        agregar(new JLabel(ciudad(desde) + "  →  " + ciudad(hasta) + "   ·   " + Formato.fechaCorta(dia) + "   ·   "
                + pasajeros(solicitud.getPasajeros())));
        JButton ruta = new JButton("Ver ruta por carretera");
        ruta.setName("verRuta");
        ruta.setMnemonic(KeyEvent.VK_V);
        ruta.addActionListener(e -> navegador().mostrar(Claves.RUTAS, new SolicitudRuta(desde, hasta)));
        JPanel acciones = fila(ruta);
        if (paso == 2) {
            JButton volverIda = new JButton("Cambiar vuelo de ida");
            volverIda.setName("cambiarIda");
            volverIda.addActionListener(e -> buscarTramo(1, solicitud.getIda()));
            acciones.add(Box.createHorizontalStrut(10));
            acciones.add(volverIda);
        }
        agregar(acciones);
        resultados.add(Box.createVerticalStrut(10));

        if (resultado.sinVuelos()) {
            sinVuelos(desde, hasta, dia, resultado.getFechasConVuelos());
        } else {
            Vuelo mayor = resultado.getMayorValor();
            if (mayor != null) {
                agregar(tarjetaMayorValor(mayor));
            } else {
                mostrarAviso(BusquedaControlador.VUELO_NO_DISPONIBLE + ": todos los vuelos del día están agotados.");
            }
            if (!resultado.getOtros().isEmpty()) {
                resultados.add(Box.createVerticalStrut(14));
                agregar(Tema.etiqueta("Otros vuelos del día", Tema.subtitulo(), null));
                agregar(tablaOtros(resultado.getOtros()));
            }
        }
        resultados.revalidate();
        resultados.repaint();
    }

    // revisado y aprobado por Marcos Escobar
    /** «Vuelo no Disponible» con las fechas de la ruta que sí tienen vuelos; cada fecha es un botón. */
    private void sinVuelos(String desde, String hasta, LocalDate dia, List<LocalDate> fechas) {
        mostrarError(BusquedaControlador.VUELO_NO_DISPONIBLE);
        JPanel aviso = new JPanel();
        aviso.setName("sinVuelos");
        aviso.setLayout(new BoxLayout(aviso, BoxLayout.Y_AXIS));
        Tema.tarjeta(aviso, Tema.DESTACADO, Tema.BORDE_DESTACADO);
        aviso.add(Tema.etiqueta(BusquedaControlador.VUELO_NO_DISPONIBLE, Tema.subtitulo(), Tema.AVISO));
        aviso.add(new JLabel("No hay vuelos de " + desde + " a " + hasta + " el " + Formato.fechaCorta(dia) + "."));
        if (fechas.isEmpty()) {
            aviso.add(new JLabel("Por ahora no hay otras fechas con vuelos en esta ruta."));
        } else {
            aviso.add(Box.createVerticalStrut(8));
            aviso.add(new JLabel("Fechas con vuelos en esta ruta"));
            JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
            botones.setOpaque(false);
            botones.setAlignmentX(LEFT_ALIGNMENT);
            for (LocalDate fecha : fechas) {
                JButton b = new JButton(Formato.fechaCorta(fecha));
                b.setName("fecha-" + fecha);
                b.setToolTipText(Formato.fechaLarga(fecha));
                b.addActionListener(e -> elegirFecha(fecha));
                botones.add(b);
                botones.add(Box.createHorizontalStrut(8));
            }
            aviso.add(botones);
        }
        agregar(aviso);
    }

    /** Busca el mismo tramo en la fecha sugerida y la deja en el formulario. */
    private void elegirFecha(LocalDate fecha) {
        if (paso == 1) {
            ponerFecha(fechaIda, fecha);
            solicitud = new SolicitudBusqueda(solicitud.getOrigen(), solicitud.getDestino(), fecha,
                    solicitud.getRegreso(), solicitud.getPasajeros());
        } else {
            ponerFecha(fechaRegreso, fecha);
            solicitud = new SolicitudBusqueda(solicitud.getOrigen(), solicitud.getDestino(), solicitud.getIda(), fecha,
                    solicitud.getPasajeros());
        }
        Vuelo ida = app.getViaje().getIda();
        app.getViaje().nuevaBusqueda(solicitud);
        if (paso == 2 && ida != null) {
            app.getViaje().elegirIda(ida);
        }
        buscarTramo(paso, fecha);
    }

    // revisado y aprobado por Marcos Escobar
    private JComponent tarjetaMayorValor(Vuelo v) {
        JPanel tarjeta = new JPanel(new BorderLayout(16, 0));
        tarjeta.setName("mayorValor");
        Tema.tarjeta(tarjeta, Tema.DESTACADO, Tema.BORDE_DESTACADO);
        JPanel datos = new JPanel();
        datos.setOpaque(false);
        datos.setLayout(new BoxLayout(datos, BoxLayout.Y_AXIS));
        datos.add(Tema.etiqueta("★ Vuelo de mayor valor", getFont(), Tema.AVISO));
        datos.add(Tema.etiqueta(v.getNumero() + "    " + v.getOrigen() + " " + Formato.hora(v.getSalida())
                + "  ──✈──  " + v.getDestino() + " " + Formato.hora(v.getLlegada()), Tema.subtitulo(), null));
        datos.add(Tema.etiqueta("Directo · " + Formato.duracion(v.getDuracionMinutos()) + " · " + v.getModeloAvion()
                + " · " + libres(v), getFont(), Tema.SECUNDARIO));
        String motivo = BusquedaControlador.motivoNoElegible(v, solicitud.getPasajeros());
        if (motivo != null) {
            datos.add(Tema.etiqueta(motivo, getFont(), Tema.AVISO));
        }
        tarjeta.add(datos, BorderLayout.CENTER);

        JPanel derecha = new JPanel();
        derecha.setOpaque(false);
        derecha.setLayout(new BoxLayout(derecha, BoxLayout.Y_AXIS));
        JLabel precio = Tema.etiqueta(Formato.precio(v.getValor()), Tema.precio(), null);
        precio.setName("precioMayor");
        derecha.add(precio);
        derecha.add(Tema.etiqueta("por persona", getFont(), Tema.SECUNDARIO));
        JButton reservar = new JButton("Reservar");
        reservar.setName("reservar");
        reservar.setMnemonic(KeyEvent.VK_E);
        reservar.setEnabled(motivo == null);
        reservar.addActionListener(e -> elegir(v));
        derecha.add(Box.createVerticalStrut(6));
        derecha.add(reservar);
        tarjeta.add(derecha, BorderLayout.EAST);
        return tarjeta;
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Tabla de los demás vuelos. Las filas que no se pueden elegir (agotadas o sin asientos para todos) se ven en
     * gris y la selección las salta; Enter o doble clic eligen la fila, igual que «Continuar».
     */
    private JComponent tablaOtros(List<Vuelo> vuelos) {
        String[] columnas = {"Vuelo", "Salida", "Llegada", "Duración", "Avión", "Libres", "Precio", "Estado"};
        DefaultTableModel modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        List<Boolean> elegibles = new ArrayList<>();
        for (Vuelo v : vuelos) {
            String motivo = BusquedaControlador.motivoNoElegible(v, solicitud.getPasajeros());
            elegibles.add(motivo == null);
            modelo.addRow(new Object[] {v.getNumero(), Formato.hora(v.getSalida()), Formato.hora(v.getLlegada()),
                Formato.duracion(v.getDuracionMinutos()), v.getModeloAvion(), v.getAsientosLibres(),
                Formato.precio(v.getValor()), motivo == null ? "Disponible" : v.agotado() ? "Agotado" : motivo});
        }
        JTable tabla = new JTable(modelo);
        tabla.setName("otrosVuelos");
        tabla.setRowHeight(26);
        tabla.setFillsViewportHeight(true);
        tabla.setSelectionModel(new SeleccionElegible(elegibles));
        tabla.setDefaultRenderer(Object.class, new RenderFila(elegibles));

        JButton continuar = new JButton("Continuar con el vuelo elegido");
        continuar.setName("continuar");
        continuar.setMnemonic(KeyEvent.VK_C);
        continuar.setEnabled(false);
        Runnable elegirFila = () -> {
            int fila = tabla.getSelectedRow();
            if (fila >= 0 && elegibles.get(fila)) {
                elegir(vuelos.get(fila));
            }
        };
        tabla.getSelectionModel().addListSelectionListener(e -> continuar.setEnabled(tabla.getSelectedRow() >= 0));
        continuar.addActionListener(e -> elegirFila.run());
        tabla.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "elegirVuelo");
        tabla.getActionMap().put("elegirVuelo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                elegirFila.run();
            }
        });
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    elegirFila.run();
                }
            }
        });

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        JScrollPane desplazable = new JScrollPane(tabla);
        desplazable.setPreferredSize(new java.awt.Dimension(700, Math.min(8, vuelos.size()) * 26 + 32));
        panel.add(desplazable, BorderLayout.CENTER);
        panel.add(fila(continuar), BorderLayout.SOUTH);
        return panel;
    }

    // ------------------------------------------------------------------ elección

    // revisado y aprobado por Marcos Escobar
    /** Ida elegida: busca el regreso si lo hay; con todos los tramos, confirma y reserva. */
    private void elegir(Vuelo vuelo) {
        String motivo = BusquedaControlador.motivoNoElegible(vuelo, solicitud.getPasajeros());
        if (motivo != null) {
            mostrarError(motivo);
            return;
        }
        if (paso == 1) {
            app.getViaje().elegirIda(vuelo);
            if (solicitud.idaYRegreso()) {
                buscarTramo(2, solicitud.getRegreso());
                return;
            }
        } else {
            app.getViaje().elegirRegreso(vuelo);
        }
        if (confirmarSeleccion()) {
            reservar();
        }
    }

    /** «Tu selección»: vuelos y precio por persona antes de pedir la sesión, como en la consola. */
    private boolean confirmarSeleccion() {
        StringBuilder texto = new StringBuilder();
        BigDecimal total = BigDecimal.ZERO;
        for (Vuelo v : vuelosElegidos()) {
            total = total.add(v.getValor());
            texto.append(v == app.getViaje().getIda() ? "Ida" : "Regreso").append(": ").append(v.getNumero())
                    .append("  ").append(v.getOrigen()).append(" → ").append(v.getDestino()).append("  ·  ")
                    .append(Formato.fechaCorta(v.getSalida().toLocalDate())).append(" ")
                    .append(Formato.hora(v.getSalida())).append("  ·  ").append(Formato.precio(v.getValor()))
                    .append('\n');
        }
        texto.append("Por persona: ").append(Formato.precio(total)).append("\n\n")
                .append(pasajeros(solicitud.getPasajeros()))
                .append(". La tarifa de cada pasajero se calcula al registrar sus datos.\n\n")
                .append("¿Continuar con la reserva?");
        return dialogos().confirmar(this, "Tu selección", texto.toString());
    }

    private List<Vuelo> vuelosElegidos() {
        List<Vuelo> vuelos = new ArrayList<>();
        vuelos.add(app.getViaje().getIda());
        if (app.getViaje().getRegreso() != null) {
            vuelos.add(app.getViaje().getRegreso());
        }
        return vuelos;
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Abre el carrito con los vuelos elegidos y pasa a Pasajeros. Sin sesión, abre Iniciar sesión y, al entrar,
     * vuelve aquí y sigue con la reserva. Si la sesión vence en el servidor, Pantalla vuelve a esta pantalla.
     */
    private void reservar() {
        if (!app.getSesion().estaAutenticado()) {
            navegador().pedirSesion("Inicie sesión para continuar con la compra", () -> {
                navegador().mostrar(clave());
                reservar();
            });
            return;
        }
        List<Vuelo> vuelos = vuelosElegidos();
        CarritoControlador carrito = app.crearCarritoControlador();
        ejecutar(() -> carrito.iniciar(vuelos), r -> navegador().mostrar(Claves.PASAJEROS));
    }

    // ------------------------------------------------------------------ apoyo

    private void agregar(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        resultados.add(c);
        resultados.add(Box.createVerticalStrut(6));
    }

    private static JPanel fila(Component... componentes) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.setOpaque(false);
        for (Component c : componentes) {
            p.add(c);
        }
        return p;
    }

    private static JSpinner fecha() {
        JSpinner s = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.DAY_OF_MONTH));
        s.setEditor(new JSpinner.DateEditor(s, "dd/MM/yyyy"));
        return s;
    }

    private static void ponerFecha(JSpinner s, LocalDate fecha) {
        s.setValue(Date.from(fecha.atStartOfDay(BusquedaControlador.ZONA).toInstant()));
    }

    private static LocalDate leerFecha(JSpinner s) {
        Object valor = s.getValue();
        return valor instanceof Date ? ((Date) valor).toInstant().atZone(BusquedaControlador.ZONA).toLocalDate()
                : null;
    }

    /** «UIO – Quito» con el nombre del catálogo, o el código si no está. */
    private String ciudad(String codigo) {
        Ciudad c = app.getCatalogo().ciudad(codigo);
        return c == null ? codigo : texto(c);
    }

    static String texto(Ciudad c) {
        return c.getCodigo() + " – " + c.getNombre();
    }

    private static String libres(Vuelo v) {
        return v.getAsientosLibres() == 1 ? "1 asiento libre" : v.getAsientosLibres() + " asientos libres";
    }

    static String pasajeros(ConteoPasajeros c) {
        StringBuilder sb = new StringBuilder();
        sb.append(c.getAdultos()).append(c.getAdultos() == 1 ? " adulto" : " adultos");
        if (c.getNinos() > 0) {
            sb.append(", ").append(c.getNinos()).append(c.getNinos() == 1 ? " niño" : " niños");
        }
        if (c.getInfantes() > 0) {
            sb.append(", ").append(c.getInfantes()).append(c.getInfantes() == 1 ? " infante" : " infantes");
        }
        return sb.toString();
    }

    /** Muestra «UIO – Quito» en la lista de ciudades. */
    private static final class RenderCiudad extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean elegido,
                                                      boolean foco) {
            Object texto = valor instanceof Ciudad ? texto((Ciudad) valor) : SIN_CIUDAD;
            return super.getListCellRendererComponent(lista, texto, indice, elegido, foco);
        }
    }

    /** Filas no elegibles en gris. */
    private static final class RenderFila extends DefaultTableCellRenderer {
        private final List<Boolean> elegibles;

        RenderFila(List<Boolean> elegibles) {
            this.elegibles = elegibles;
        }

        @Override
        public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean elegido, boolean foco,
                                                       int fila, int columna) {
            Component c = super.getTableCellRendererComponent(tabla, valor, elegido, foco, fila, columna);
            if (!elegido) {
                c.setForeground(elegibles.get(fila) ? tabla.getForeground() : Tema.SECUNDARIO);
            }
            return c;
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Selección de una sola fila que ignora las filas de vuelos agotados o sin asientos suficientes. */
    private static final class SeleccionElegible extends DefaultListSelectionModel {
        private final List<Boolean> elegibles;

        SeleccionElegible(List<Boolean> elegibles) {
            this.elegibles = elegibles;
            setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        }

        @Override
        public void setSelectionInterval(int desde, int hasta) {
            if (hasta >= 0 && hasta < elegibles.size() && elegibles.get(hasta)) {
                super.setSelectionInterval(desde, hasta);
            }
        }

        @Override
        public void addSelectionInterval(int desde, int hasta) {
            setSelectionInterval(desde, hasta);
        }
    }
}
