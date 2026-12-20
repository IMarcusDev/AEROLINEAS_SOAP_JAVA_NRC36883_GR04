package ec.edu.monster.vista.pantallas;

import ec.edu.monster.controlador.LoginControlador;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Formulario;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

// revisado y aprobado por Marcos Escobar
/**
 * Registro de cliente con las validaciones del móvil. Si el servidor lo acepta, la sesión se inicia sola con la
 * misma clave, como en la consola y el móvil; si el inicio automático falla, se abre Iniciar sesión.
 */
public class RegistroPantalla extends Pantalla {

    private final LoginControlador login;
    private final JTextField cedula = new JTextField(22);
    private final JTextField nombres = new JTextField(22);
    private final JTextField correo = new JTextField(22);
    private final JTextField usuario = new JTextField(22);
    private final JPasswordField clave = new JPasswordField(22);
    private final JPasswordField confirmacion = new JPasswordField(22);
    private final JButton crear = new JButton("Crear cuenta");
    private final JButton volver = new JButton("Ya tengo cuenta");

    // revisado y aprobado por Marcos Escobar
    public RegistroPantalla(Contexto ctx) {
        super(ctx, "Registrarse");
        login = app.crearLoginControlador();
        nombrar(cedula, "cedula");
        nombrar(nombres, "nombres");
        nombrar(correo, "correo");
        nombrar(usuario, "usuario");
        nombrar(clave, "clave");
        nombrar(confirmacion, "confirmacion");
        nombrar(crear, "crear");
        nombrar(volver, "volver");
        crear.setMnemonic(KeyEvent.VK_R);
        volver.setMnemonic(KeyEvent.VK_Y);
        crear.addActionListener(e -> crear());
        volver.addActionListener(e -> navegador().mostrar(Claves.LOGIN));
        enterPulsa(crear, cedula, nombres, correo, usuario, clave, confirmacion);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        botones.setOpaque(false);
        botones.add(crear);
        botones.add(Box.createHorizontalStrut(10));
        botones.add(volver);

        Formulario f = new Formulario()
                .fila(Tema.etiqueta("Complete sus datos. Al terminar, la sesión se inicia sola.", getFont(),
                        Tema.SECUNDARIO))
                .fila(etiquetaPara("Cédula", 'D', cedula), cedula)
                .fila(etiquetaPara("Nombres y apellidos", 'N', nombres), nombres)
                .fila(etiquetaPara("Correo", 'O', correo), correo)
                .fila(etiquetaPara("Usuario", 'U', usuario), usuario)
                .fila(etiquetaPara("Clave", 'C', clave), clave)
                .fila(etiquetaPara("Confirme la clave", 'F', confirmacion), confirmacion)
                .fila(botones);
        JPanel contenido = new JPanel(new BorderLayout());
        contenido.setOpaque(false);
        contenido.add(f, BorderLayout.NORTH);
        setContenido(contenido);
    }

    private static void nombrar(JComponent c, String nombre) {
        c.setName(nombre);
    }

    @Override
    public String clave() {
        return Claves.REGISTRO;
    }

    @Override
    public JButton botonPorOmision() {
        return crear;
    }

    @Override
    public void alMostrar(Object parametro) {
        limpiarClaves();
        cedula.requestFocusInWindow();
    }

    private void limpiarClaves() {
        clave.setText("");
        confirmacion.setText("");
    }

    // revisado y aprobado por Marcos Escobar
    private void crear() {
        String c = cedula.getText();
        String n = nombres.getText();
        String m = correo.getText();
        String u = usuario.getText();
        String k = new String(clave.getPassword());
        String k2 = new String(confirmacion.getPassword());
        ValidacionResultado validacion = login.validarRegistro(c, n, m, u, k, k2);
        if (!validacion.isValido()) {
            limpiarClaves();
            mostrarError(validacion.getMensaje());
            return;
        }
        ejecutar(() -> login.registrar(c, n, m, u, k, k2), r -> {
            limpiarClaves();
            if (r.getDatos() != null) {
                navegador().sesionIniciada();
                navegador().getPantallaActual().mostrarExito(r.getMensaje());
                return;
            }
            navegador().mostrar(Claves.LOGIN);
            navegador().getPantallaActual().mostrarAviso(r.getMensaje() + ". Inicie sesión con su usuario y clave.");
        }, r -> {
            limpiarClaves();
            mostrarError(r.getMensaje());
        });
    }
}
