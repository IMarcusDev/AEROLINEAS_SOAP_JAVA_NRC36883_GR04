package ec.edu.monster.vista.accesos;

import ec.edu.monster.controlador.VerificacionControlador;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Formulario;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.KeyEvent;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

// revisado y aprobado por Marcos Escobar
/**
 * Verificar boleto escribiendo o pegando el texto del código QR, como en la consola; no exige sesión. Un boleto
 * válido muestra el vuelo, el asiento («En brazos» para el infante), la clase con tilde, el grupo y el PNR.
 */
public class VerificarPantalla extends Pantalla {

    public static final String VALIDO = "Boleto válido";
    private static final Color FONDO_VALIDO = new Color(0xE8F5E9);

    private final VerificacionControlador controlador;
    private final JTextField codigo = new JTextField(36);
    private final JButton verificar = new JButton("Verificar");
    private final JPanel resultado = new JPanel(new BorderLayout());

    // revisado y aprobado por Marcos Escobar
    public VerificarPantalla(Contexto ctx) {
        super(ctx, "Verificar boleto");
        controlador = app.crearVerificacionControlador();
        codigo.setName("codigoQr");
        codigo.putClientProperty("JTextField.placeholderText", VerificacionControlador.CODIGO_VACIO);
        verificar.setName("verificar");
        verificar.setMnemonic(KeyEvent.VK_F);
        verificar.addActionListener(e -> verificar());
        enterPulsa(verificar, codigo);
        resultado.setName("resultadoBoleto");
        resultado.setOpaque(false);

        JPanel contenido = new JPanel(new BorderLayout(0, 14));
        contenido.setOpaque(false);
        contenido.add(new Formulario()
                .fila(etiquetaPara("Código QR del boleto", 'Q', codigo), codigo)
                .fila(Tema.etiqueta("Pegue el texto del QR del pase, por ejemplo VIAJECITOS|BOLETO|…", getFont(),
                        Tema.SECUNDARIO))
                .fila(verificar), BorderLayout.NORTH);
        contenido.add(resultado, BorderLayout.CENTER);
        setContenido(contenido);
    }

    @Override
    public String clave() {
        return Claves.VERIFICAR;
    }

    @Override
    public JButton botonPorOmision() {
        return verificar;
    }

    // revisado y aprobado por Marcos Escobar
    /** Un código vacío se rechaza sin llamar al servidor; el código escrito se conserva tras un error. */
    private void verificar() {
        limpiarResultado();
        if (VerificacionControlador.limpiar(codigo.getText()).isEmpty()) {
            mostrarError(VerificacionControlador.CODIGO_VACIO);
            codigo.requestFocusInWindow();
            return;
        }
        String texto = codigo.getText();
        ejecutar(() -> controlador.verificar(texto), r -> {
            mostrarExito(VALIDO);
            mostrarBoleto(r.getDatos());
        });
    }

    // revisado y aprobado por Marcos Escobar
    private void mostrarBoleto(Boleto b) {
        JPanel tarjeta = new JPanel();
        tarjeta.setName("tarjetaBoleto");
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        Tema.tarjeta(tarjeta, FONDO_VALIDO, Tema.EXITO);
        tarjeta.add(Tema.etiqueta("✔ " + VALIDO, Tema.subtitulo(), Tema.EXITO));
        tarjeta.add(Tema.etiqueta(b.getPasajero(), Tema.subtitulo(), null));
        tarjeta.add(new JLabel(b.getOrigen() + "  ──✈──  " + b.getDestino()));
        tarjeta.add(dato("vueloBoleto", "Vuelo", b.getNumeroVuelo()));
        tarjeta.add(dato("salidaBoleto", "Salida", Formato.fechaHora(b.getSalida())));
        tarjeta.add(dato("asientoBoleto", "Asiento", PanelFactura.asiento(b)));
        tarjeta.add(dato("claseBoleto", "Clase", PanelFactura.clase(b.getClase())));
        tarjeta.add(dato("grupoBoleto", "Grupo", PanelFactura.grupo(b)));
        tarjeta.add(dato("pnrBoleto", "Reserva", b.getCodigoReserva() == null || b.getCodigoReserva().isEmpty()
                ? Formato.SIN_DATO : b.getCodigoReserva()));
        tarjeta.add(dato("tipoBoleto", "Pasajero", b.getTipo() == null ? Formato.SIN_DATO : b.getTipo().getEtiqueta()));
        if (b.esInfante()) {
            JLabel brazos = Tema.etiqueta(PanelFactura.enBrazos(b), getFont(), Tema.AVISO);
            brazos.setName("enBrazos");
            tarjeta.add(brazos);
        }
        tarjeta.add(dato("estadoBoleto", "Estado", b.getEstado()));
        resultado.add(tarjeta, BorderLayout.NORTH);
        resultado.revalidate();
        resultado.repaint();
    }

    private static JLabel dato(String nombre, String etiqueta, String valor) {
        JLabel l = new JLabel(etiqueta + ": " + valor);
        l.setName(nombre);
        return l;
    }

    private void limpiarResultado() {
        resultado.removeAll();
        resultado.revalidate();
        resultado.repaint();
    }
}
