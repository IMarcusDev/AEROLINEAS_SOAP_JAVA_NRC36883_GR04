package ec.edu.monster;

import com.formdev.flatlaf.FlatLightLaf;
import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.vista.PanelPrincipal;
import ec.edu.monster.vista.base.DialogosSwing;
import ec.edu.monster.vista.base.Ejecutor;
import ec.edu.monster.vista.base.Tema;
import java.awt.Dimension;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

// revisado y aprobado por Marcos Escobar
/**
 * Viajecitos SA de escritorio. El primer argumento es la URL del servidor Cóndor (por omisión el Payara local):
 * java -jar ESC_VIAJECITOS_JAVA_SOAP.jar http://IP:8080/WS_CONDOR_JAVA_SOAP/
 */
public final class Main {

    private Main() { }

    // revisado y aprobado por Marcos Escobar
    public static void main(String[] args) {
        String url = SoapConfig.normalizarUrl(args.length > 0 ? args[0] : null);
        SwingUtilities.invokeLater(() -> abrir(url));
    }

    // revisado y aprobado por Marcos Escobar
    /** Apariencia FlatLaf clara y la ventana con PanelPrincipal; se llama en el hilo de Swing. */
    private static void abrir(String url) {
        FlatLightLaf.setup();
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        JFrame ventana = new JFrame("Viajecitos SA");
        DialogosSwing dialogos = new DialogosSwing();
        PanelPrincipal panel = new PanelPrincipal(AplicacionEscritorio.crear(url), dialogos, Ejecutor.swing());
        ventana.setContentPane(panel);
        ImageIcon icono = Tema.imagen("monstruo_mike.png", 64);
        if (icono != null) {
            ventana.setIconImage(icono.getImage());
        }
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        ventana.setMinimumSize(new Dimension(1100, 720));
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
        panel.mostrar(panel.getPantallaActual().clave());
        panel.iniciarReloj();
    }
}
