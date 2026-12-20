package ec.edu.monster.vista;

import ec.edu.monster.AplicacionEscritorio;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.CuentaRegresiva;
import ec.edu.monster.controlador.LoginControlador;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Dialogos;
import ec.edu.monster.vista.base.Ejecutor;
import ec.edu.monster.vista.base.Navegador;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

// revisado y aprobado por Marcos Escobar
/**
 * Contenido de la ventana: barra lateral, cabecera y las pantallas en un CardLayout. Es un JPanel para que las
 * pruebas lo usen sin monitor; Main lo coloca dentro de un JFrame.
 *
 * <p>La barra lateral tiene un lugar fijo para cada sección de {@link #MENU} (Inicio, Buscar vuelos, Mis viajes,
 * Verificar boleto, Rutas, Oficinas y Convertir moneda). Una sección cuya pantalla aún no está registrada se ve
 * deshabilitada con el aviso «Disponible próximamente»; al registrar la pantalla con su clave en
 * {@link Pantallas#registrar} el botón se habilita solo. Pasajeros, Asientos y Pago no van en la barra: se llega a
 * ellas con Navegador.mostrar desde la búsqueda o desde «Retomar».</p>
 *
 * <p>La cabecera muestra la sesión y la cuenta regresiva de la reserva («Reserva vence en mm:ss», en rojo el
 * último minuto). Las pantallas del carrito llaman a {@link #actualizarCabecera()} tras cada operación; el
 * temporizador de {@link #iniciarReloj()} la refresca cada segundo y, si la reserva vence sin una operación en
 * curso, borra el carrito local, avisa y vuelve a Inicio.</p>
 */
public class PanelPrincipal extends JPanel implements Navegador {

    /** Secciones de la barra lateral en orden: clave, texto y letra de acceso (Alt+letra). */
    static final Object[][] MENU = {
        {Claves.INICIO, "Inicio", KeyEvent.VK_I},
        {Claves.BUSCAR, "Buscar vuelos", KeyEvent.VK_B},
        {Claves.MIS_VIAJES, "Mis viajes", KeyEvent.VK_M},
        {Claves.VERIFICAR, "Verificar boleto", KeyEvent.VK_V},
        {Claves.RUTAS, "Rutas", KeyEvent.VK_R},
        {Claves.OFICINAS, "Oficinas", KeyEvent.VK_O},
        {Claves.CONVERSION, "Convertir moneda", KeyEvent.VK_C},
    };

    public static final String PROXIMAMENTE = "Disponible próximamente";

    private final AplicacionEscritorio app;
    private final Contexto contexto;
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel centro = new JPanel(tarjetas);
    private final Map<String, Pantalla> pantallas = new LinkedHashMap<>();
    private final Map<String, JToggleButton> botonesMenu = new LinkedHashMap<>();
    private final ButtonGroup grupoMenu = new ButtonGroup();
    private final JButton botonSesion = new JButton("Iniciar sesión");
    private final JLabel usuario = new JLabel();
    private final JLabel reserva = new JLabel();
    private final List<Component> lateral = new ArrayList<>();

    private Pantalla actual;
    private Runnable despuesDeIniciar;
    private boolean ocupado;
    private Timer reloj;

    // revisado y aprobado por Marcos Escobar
    public PanelPrincipal(AplicacionEscritorio app, Dialogos dialogos, Ejecutor ejecutor) {
        super(new BorderLayout());
        this.app = app;
        this.contexto = new Contexto(app, dialogos, ejecutor, this);
        add(armarLateral(), BorderLayout.WEST);
        add(armarCabecera(), BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
        Pantallas.registrar(this, contexto);
        mostrar(Claves.INICIO);
    }

    public Contexto getContexto() {
        return contexto;
    }

    // ------------------------------------------------------------------ registro

    // revisado y aprobado por Marcos Escobar
    /** Agrega la pantalla al CardLayout con su clave y habilita su sección de la barra lateral, si tiene una. */
    public void registrar(Pantalla pantalla) {
        Pantalla anterior = pantallas.put(pantalla.clave(), pantalla);
        if (anterior != null) {
            centro.remove(anterior);
        }
        centro.add(pantalla, pantalla.clave());
        JToggleButton boton = botonesMenu.get(pantalla.clave());
        if (boton != null) {
            boton.setEnabled(!ocupado);
            boton.setToolTipText(null);
        }
    }

    @Override
    public boolean registrada(String clave) {
        return pantallas.containsKey(clave);
    }

    public Pantalla pantalla(String clave) {
        return pantallas.get(clave);
    }

    @Override
    public Pantalla getPantallaActual() {
        return actual;
    }

    // ------------------------------------------------------------------ navegación

    @Override
    public boolean mostrar(String clave) {
        return mostrar(clave, null);
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public boolean mostrar(String clave, Object parametro) {
        Pantalla destino = pantallas.get(clave);
        if (destino == null) {
            contexto.getDialogos().mensaje(this, "Viajecitos", NO_DISPONIBLE);
            return false;
        }
        if (destino.requiereSesion() && !app.getSesion().estaAutenticado()) {
            pedirSesion(destino.motivoSesion(), () -> mostrar(clave, parametro));
            return false;
        }
        if (!Claves.LOGIN.equals(clave) && !Claves.REGISTRO.equals(clave)) {
            despuesDeIniciar = null;
        }
        actual = destino;
        tarjetas.show(centro, clave);
        JToggleButton boton = botonesMenu.get(clave);
        if (boton != null) {
            boton.setSelected(true);
        } else {
            grupoMenu.clearSelection();
        }
        destino.limpiarMensaje();
        destino.alMostrar(parametro);
        botonPorOmision();
        actualizarCabecera();
        return true;
    }

    private void botonPorOmision() {
        JRootPane raiz = SwingUtilities.getRootPane(this);
        if (raiz != null) {
            raiz.setDefaultButton(actual.botonPorOmision());
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void pedirSesion(String motivo, Runnable alIniciar) {
        mostrar(Claves.LOGIN);
        despuesDeIniciar = alIniciar;
        if (motivo != null) {
            actual.mostrarAviso(motivo);
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Borra la sesión local, abre Iniciar sesión con el aviso en rojo y, al volver a entrar, regresa a origen. */
    @Override
    public void sesionVencida(Pantalla origen) {
        app.getSesion().limpiar();
        String clave = origen.clave();
        pedirSesion(null, () -> mostrar(clave));
        actual.mostrarError(Pantalla.SESION_VENCIDA);
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void sesionIniciada() {
        Runnable pendiente = despuesDeIniciar;
        despuesDeIniciar = null;
        if (pendiente != null) {
            pendiente.run();
        } else {
            mostrar(Claves.INICIO);
        }
        actualizarCabecera();
    }

    // revisado y aprobado por Marcos Escobar
    /** Cierra la sesión; el carrito del equipo se borra, pero el servidor lo conserva mientras siga vigente. */
    public void cerrarSesion() {
        if (!app.getSesion().estaAutenticado() || ocupado) {
            return;
        }
        String nombre = app.getSesion().getSesion().getUsuario();
        if (!contexto.getDialogos().confirmar(this, "Cerrar sesión", "¿Cerrar la sesión de " + nombre + "?")) {
            return;
        }
        LoginControlador login = app.crearLoginControlador();
        ocupado(true);
        contexto.getEjecutor().ejecutar(() -> {
            try {
                return login.logout();
            } catch (RuntimeException e) {
                app.getSesion().limpiar();
                return null;
            }
        }, r -> {
            ocupado(false);
            app.getCarrito().limpiar();
            mostrar(Claves.INICIO);
            actual.mostrarExito("Sesión cerrada");
        });
    }

    // ------------------------------------------------------------------ estado

    // revisado y aprobado por Marcos Escobar
    @Override
    public void ocupado(boolean valor) {
        ocupado = valor;
        for (Component c : lateral) {
            c.setEnabled(!valor);
        }
        for (Map.Entry<String, JToggleButton> e : botonesMenu.entrySet()) {
            e.getValue().setEnabled(!valor && pantallas.containsKey(e.getKey()));
        }
    }

    @Override
    public boolean isOcupado() {
        return ocupado;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void actualizarCabecera() {
        boolean sesion = app.getSesion().estaAutenticado();
        usuario.setText(sesion ? "● Sesión de " + app.getSesion().getSesion().getUsuario() : "○ Sin sesión");
        usuario.setForeground(sesion ? Tema.EXITO : Tema.SECUNDARIO);
        botonSesion.setText(sesion ? "Cerrar sesión" : "Iniciar sesión");
        botonSesion.setMnemonic(sesion ? KeyEvent.VK_E : KeyEvent.VK_S);
        actualizarReserva();
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Cuenta regresiva de la cabecera, con el mismo texto de la consola. Si la reserva venció según el reloj y no
     * hay una operación en curso, se borra el carrito local, se avisa y se vuelve a Inicio.
     */
    public void actualizarReserva() {
        CarritoControlador carrito = app.crearCarritoControlador();
        if (!ocupado && carrito.actual() != null && app.getCarrito().getVence() != null
                && CuentaRegresiva.vencida(carrito.segundosRestantes())) {
            app.getCarrito().limpiar();
            reserva.setText("");
            reserva.setVisible(false);
            contexto.getDialogos().mensaje(this, "Reserva vencida", CarritoControlador.RESERVA_VENCIDA);
            mostrar(Claves.INICIO);
            return;
        }
        if (!carrito.hayReservaAbierta()) {
            reserva.setText("");
            reserva.setVisible(false);
            return;
        }
        long segundos = carrito.segundosRestantes();
        reserva.setText("Reserva vence en " + CuentaRegresiva.texto(segundos));
        reserva.setForeground(CuentaRegresiva.enAviso(segundos) ? Tema.ERROR : Tema.AVISO);
        reserva.setVisible(true);
    }

    /** «Reserva vence en mm:ss», o vacío si no hay asientos retenidos. */
    public String getTextoReserva() {
        return reserva.getText();
    }

    public String getTextoUsuario() {
        return usuario.getText();
    }

    public JButton getBotonSesion() {
        return botonSesion;
    }

    public JToggleButton botonMenu(String clave) {
        return botonesMenu.get(clave);
    }

    // revisado y aprobado por Marcos Escobar
    /** Refresca la cabecera cada segundo; solo lo inicia Main, para que las pruebas no dependan del tiempo. */
    public void iniciarReloj() {
        if (reloj == null) {
            reloj = new Timer(1000, e -> actualizarReserva());
            reloj.start();
        }
    }

    // ------------------------------------------------------------------ armado

    private JPanel armarLateral() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Tema.LATERAL);
        panel.setBorder(Tema.margen(14));
        panel.setPreferredSize(new Dimension(210, 0));

        ImageIcon icono = Tema.imagen("monstruo_mike.png", 56);
        JLabel marca = Tema.etiqueta("Viajecitos", Tema.titulo(), Tema.PRIMARIO);
        if (icono != null) {
            marca.setIcon(icono);
        }
        marca.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(marca);
        panel.add(Box.createVerticalStrut(18));

        for (Object[] entrada : MENU) {
            String clave = (String) entrada[0];
            JToggleButton boton = new JToggleButton((String) entrada[1]);
            boton.setName("menu-" + clave);
            boton.setMnemonic((Integer) entrada[2]);
            boton.setHorizontalAlignment(JToggleButton.LEFT);
            boton.setAlignmentX(LEFT_ALIGNMENT);
            boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            boton.setEnabled(false);
            boton.setToolTipText(PROXIMAMENTE);
            boton.addActionListener(e -> {
                if (!mostrar(clave) && actual != null) {
                    JToggleButton seleccionado = botonesMenu.get(actual.clave());
                    if (seleccionado != null) {
                        seleccionado.setSelected(true);
                    } else {
                        grupoMenu.clearSelection();
                    }
                }
            });
            grupoMenu.add(boton);
            botonesMenu.put(clave, boton);
            panel.add(boton);
            panel.add(Box.createVerticalStrut(4));
        }
        panel.add(Box.createVerticalGlue());
        botonSesion.setName("botonSesion");
        botonSesion.setAlignmentX(LEFT_ALIGNMENT);
        botonSesion.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        botonSesion.addActionListener(e -> {
            if (app.getSesion().estaAutenticado()) {
                cerrarSesion();
            } else {
                mostrar(Claves.LOGIN);
            }
        });
        lateral.add(botonSesion);
        panel.add(botonSesion);
        return panel;
    }

    private JPanel armarCabecera() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.LATERAL.darker()), Tema.margen(10)));
        usuario.setName("usuario");
        reserva.setName("reserva");
        reserva.setFont(Tema.subtitulo());
        reserva.setVisible(false);
        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        derecha.setOpaque(false);
        derecha.add(reserva);
        derecha.add(usuario);
        JLabel servidor = Tema.etiqueta("Servidor: " + app.getUrlBase(), getFont(), Tema.SECUNDARIO);
        panel.add(servidor, BorderLayout.WEST);
        panel.add(derecha, BorderLayout.EAST);
        return panel;
    }
}
