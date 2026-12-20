package ec.edu.monster.vista.base;

import ec.edu.monster.AplicacionEscritorio;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.modelos.data.Resultado;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.text.JTextComponent;

// revisado y aprobado por Marcos Escobar
/**
 * Base de las pantallas del escritorio, el equivalente de Pantalla en la consola. Cada pantalla es un JPanel
 * que vive en el CardLayout de PanelPrincipal, así que conserva lo escrito al cambiar de pantalla.
 *
 * <p>Las llamadas a los controladores pasan por {@link #ejecutar}: se bloquean los controles de la pantalla y la
 * barra lateral, el trabajo corre en el Ejecutor (SwingWorker en la aplicación) y al terminar se desbloquean, se
 * muestra el error en rojo bajo el título o se llama a alExito. La sesión vencida abre Iniciar sesión y, al
 * volver a entrar, regresa a esta pantalla con sus datos.</p>
 *
 * <p>Para agregar una pantalla: heredar de esta clase, devolver una clave de {@link Claves} en {@link #clave()},
 * armar los controles con {@link #setContenido} y registrarla con una línea en ec.edu.monster.vista.Pantallas.</p>
 */
public abstract class Pantalla extends JPanel {

    public static final String SESION_VENCIDA = "Su sesión venció. Inicie sesión nuevamente.";
    public static final String ERROR_INESPERADO = "Ocurrió un error inesperado. Intente nuevamente.";
    public static final String PROCESANDO = "Procesando…";

    protected final Contexto ctx;
    protected final AplicacionEscritorio app;

    private final JLabel titulo;
    private final JLabel mensaje = new JLabel(" ");
    private final JPanel cuerpo = new JPanel(new BorderLayout());
    private final List<Component> bloqueados = new ArrayList<>();
    private boolean procesando;

    // revisado y aprobado por Marcos Escobar
    protected Pantalla(Contexto ctx, String textoTitulo) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.app = ctx.getApp();
        setBorder(Tema.margen(20));
        titulo = Tema.etiqueta(textoTitulo, Tema.titulo(), Tema.PRIMARIO);
        mensaje.setName("mensaje");
        mensaje.setBorder(BorderFactory.createEmptyBorder(6, 0, 10, 0));
        JPanel norte = new JPanel();
        norte.setLayout(new BoxLayout(norte, BoxLayout.Y_AXIS));
        norte.setOpaque(false);
        titulo.setAlignmentX(LEFT_ALIGNMENT);
        mensaje.setAlignmentX(LEFT_ALIGNMENT);
        norte.add(titulo);
        norte.add(Box.createVerticalStrut(4));
        norte.add(mensaje);
        add(norte, BorderLayout.NORTH);
        cuerpo.setOpaque(false);
        add(cuerpo, BorderLayout.CENTER);
    }

    /** Clave de la pantalla en el CardLayout (ver Claves). */
    public abstract String clave();

    /** Texto del título, también el de la barra lateral. */
    public String getTitulo() {
        return titulo.getText();
    }

    /** Las pantallas que exigen sesión (Mis viajes, Convertir moneda) piden Iniciar sesión antes de mostrarse. */
    public boolean requiereSesion() {
        return false;
    }

    /** Aviso que se muestra en Iniciar sesión cuando requiereSesion es true. */
    public String motivoSesion() {
        return "Inicie sesión para continuar";
    }

    /** Botón que se activa con Enter; PanelPrincipal lo pone como botón por omisión de la ventana. */
    public JButton botonPorOmision() {
        return null;
    }

    /**
     * Se llama cada vez que la pantalla se muestra, después de borrar el mensaje anterior. El parámetro es el de
     * Navegador.mostrar(clave, parametro) o null.
     */
    public void alMostrar(Object parametro) {
        // Por omisión no hace nada.
    }

    protected void setContenido(JComponent contenido) {
        cuerpo.removeAll();
        cuerpo.add(contenido, BorderLayout.CENTER);
        cuerpo.revalidate();
        cuerpo.repaint();
    }

    protected Navegador navegador() {
        return ctx.getNavegador();
    }

    protected Dialogos dialogos() {
        return ctx.getDialogos();
    }

    // ------------------------------------------------------------------ mensajes

    // revisado y aprobado por Marcos Escobar
    /** Error en rojo bajo el título; los datos del formulario no se tocan. */
    public void mostrarError(String texto) {
        ponerMensaje(texto, Tema.ERROR, "✖ ");
    }

    public void mostrarExito(String texto) {
        ponerMensaje(texto, Tema.EXITO, "✔ ");
    }

    public void mostrarAviso(String texto) {
        ponerMensaje(texto, Tema.AVISO, "");
    }

    public void limpiarMensaje() {
        mensaje.setText(" ");
        mensaje.setForeground(Tema.SECUNDARIO);
    }

    /** Texto del mensaje sin el símbolo inicial; vacío si no hay mensaje. */
    public String getMensaje() {
        String texto = mensaje.getText().trim();
        return texto.startsWith("✖ ") || texto.startsWith("✔ ") ? texto.substring(2) : texto;
    }

    public Color getColorMensaje() {
        return mensaje.getForeground();
    }

    private void ponerMensaje(String texto, Color color, String simbolo) {
        boolean vacio = texto == null || texto.isEmpty();
        mensaje.setText(vacio ? " " : simbolo + texto);
        mensaje.setForeground(color);
    }

    // ------------------------------------------------------------------ trabajo

    public boolean isProcesando() {
        return procesando;
    }

    // revisado y aprobado por Marcos Escobar
    /** Ejecuta la tarea; un fallo se muestra con {@link #fallo} y un éxito llama a alExito. */
    protected <T> void ejecutar(Supplier<Resultado<T>> tarea, Consumer<Resultado<T>> alExito) {
        ejecutar(tarea, alExito, this::fallo);
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Bloquea los controles, ejecuta la tarea en el Ejecutor y, ya en el hilo de Swing, los desbloquea antes de
     * llamar a alExito o alFallar. La sesión vencida siempre se atiende aquí. Una excepción no prevista se
     * convierte en ERROR_INESPERADO para que ningún error cierre la aplicación, como en la consola.
     */
    protected <T> void ejecutar(Supplier<Resultado<T>> tarea, Consumer<Resultado<T>> alExito,
                                Consumer<Resultado<T>> alFallar) {
        if (procesando) {
            return;
        }
        bloquear();
        mostrarAviso(PROCESANDO);
        ctx.getEjecutor().ejecutar(() -> {
            try {
                Resultado<T> r = tarea.get();
                return r == null ? Resultado.<T>error(ERROR_INESPERADO) : r;
            } catch (RuntimeException e) {
                return Resultado.<T>error(ERROR_INESPERADO);
            }
        }, r -> {
            desbloquear();
            limpiarMensaje();
            if (r.isSesionExpirada()) {
                fallo(r);
            } else if (r.isExito()) {
                alExito.accept(r);
            } else {
                alFallar.accept(r);
            }
            navegador().actualizarCabecera();
        });
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Muestra el error de un resultado. Devuelve true si la pantalla deja de ser válida: la sesión venció (se
     * abre Iniciar sesión) o la reserva venció o ya no existe (se borra el carrito local, como en la consola).
     */
    protected boolean fallo(Resultado<?> resultado) {
        if (resultado.isSesionExpirada()) {
            navegador().sesionVencida(this);
            return true;
        }
        String texto = resultado.getMensaje();
        if (CarritoControlador.RESERVA_VENCIDA.equals(texto) || CarritoControlador.SIN_CARRITO.equals(texto)) {
            app.getCarrito().limpiar();
            mostrarError(texto);
            return true;
        }
        mostrarError(texto == null || texto.isEmpty() ? "No se pudo completar la operación" : texto);
        return false;
    }

    // revisado y aprobado por Marcos Escobar
    /** Deshabilita los controles activos de la pantalla y la barra lateral; recuerda cuáles para devolverlos. */
    private void bloquear() {
        procesando = true;
        bloqueados.clear();
        recolectar(cuerpo, bloqueados);
        for (Component c : bloqueados) {
            c.setEnabled(false);
        }
        navegador().ocupado(true);
    }

    private void desbloquear() {
        for (Component c : bloqueados) {
            c.setEnabled(true);
        }
        bloqueados.clear();
        procesando = false;
        navegador().ocupado(false);
    }

    private static void recolectar(Container contenedor, List<Component> destino) {
        for (Component c : contenedor.getComponents()) {
            if (c.isEnabled() && esControl(c)) {
                destino.add(c);
            }
            if (c instanceof Container && !(c instanceof JSpinner) && !(c instanceof JComboBox)) {
                recolectar((Container) c, destino);
            }
        }
    }

    private static boolean esControl(Component c) {
        return c instanceof AbstractButton || c instanceof JTextComponent || c instanceof JComboBox
                || c instanceof JSpinner || c instanceof JTable || c instanceof JList || c instanceof JSlider;
    }

    // ------------------------------------------------------------------ teclado

    // revisado y aprobado por Marcos Escobar
    /** Enter en el campo pulsa el botón, aunque la pantalla no tenga todavía una ventana con botón por omisión. */
    protected static void enterPulsa(JButton boton, JTextField... campos) {
        for (JTextField campo : campos) {
            campo.addActionListener(e -> {
                if (boton.isEnabled()) {
                    boton.doClick();
                }
            });
        }
    }

    /** Etiqueta con la letra de acceso (Alt+letra) que lleva el foco al campo. */
    protected static JLabel etiquetaPara(String texto, char letra, JComponent campo) {
        JLabel l = new JLabel(texto);
        l.setDisplayedMnemonic(letra);
        l.setLabelFor(campo);
        return l;
    }
}
