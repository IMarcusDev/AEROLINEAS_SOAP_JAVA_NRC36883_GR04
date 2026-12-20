package ec.edu.monster.vista.pantallas;

import ec.edu.monster.controlador.LoginControlador;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Formulario;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

// revisado y aprobado por Marcos Escobar
/**
 * ECUD1 Iniciar sesión, con las validaciones y los mensajes del móvil. La clave se borra si el inicio falla; el
 * usuario se conserva. Al entrar se vuelve a la acción pendiente (por ejemplo, la reserva) o a Inicio.
 */
public class LoginPantalla extends Pantalla {

    private final LoginControlador login;
    private final JTextField usuario = new JTextField(22);
    private final JPasswordField clave = new JPasswordField(22);
    private final JButton entrar = new JButton("Entrar");
    private final JButton registrarme = new JButton("Registrarme como cliente");

    // revisado y aprobado por Marcos Escobar
    public LoginPantalla(Contexto ctx) {
        super(ctx, "Iniciar sesión");
        login = app.crearLoginControlador();
        usuario.setName("usuario");
        clave.setName("clave");
        entrar.setName("entrar");
        registrarme.setName("registrarme");
        entrar.setMnemonic(KeyEvent.VK_N);
        registrarme.setMnemonic(KeyEvent.VK_G);
        entrar.addActionListener(e -> entrar());
        registrarme.addActionListener(e -> navegador().mostrar(Claves.REGISTRO));
        enterPulsa(entrar, usuario, clave);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        botones.setOpaque(false);
        botones.add(entrar);
        botones.add(javax.swing.Box.createHorizontalStrut(10));
        botones.add(registrarme);

        Formulario f = new Formulario()
                .fila(Tema.etiqueta("Bienvenido a Viajecitos", Tema.subtitulo(), null))
                .fila(Tema.etiqueta("Inicie sesión para comprar y convertir importes", getFont(), Tema.SECUNDARIO))
                .fila(etiquetaPara("Usuario", 'U', usuario), usuario)
                .fila(etiquetaPara("Clave", 'C', clave), clave)
                .fila(botones);
        JPanel contenido = new JPanel(new BorderLayout());
        contenido.setOpaque(false);
        contenido.add(f, BorderLayout.NORTH);
        setContenido(contenido);
    }

    @Override
    public String clave() {
        return Claves.LOGIN;
    }

    @Override
    public JButton botonPorOmision() {
        return entrar;
    }

    @Override
    public void alMostrar(Object parametro) {
        clave.setText("");
        (usuario.getText().isEmpty() ? usuario : clave).requestFocusInWindow();
    }

    // revisado y aprobado por Marcos Escobar
    private void entrar() {
        String textoUsuario = usuario.getText();
        String textoClave = new String(clave.getPassword());
        ValidacionResultado validacion = login.validarLogin(textoUsuario, textoClave);
        if (!validacion.isValido()) {
            clave.setText("");
            mostrarError(validacion.getMensaje());
            (validacion.getCampo() == Campo.USUARIO ? usuario : clave).requestFocusInWindow();
            return;
        }
        ejecutar(() -> login.login(textoUsuario, textoClave), r -> {
            clave.setText("");
            navegador().sesionIniciada();
            Pantalla siguiente = navegador().getPantallaActual();
            if (siguiente.getMensaje().isEmpty()) {
                siguiente.mostrarExito("Bienvenido, " + r.getDatos().getUsuario());
            }
        }, r -> {
            clave.setText("");
            mostrarError(r.getMensaje());
            clave.requestFocusInWindow();
        });
    }
}
