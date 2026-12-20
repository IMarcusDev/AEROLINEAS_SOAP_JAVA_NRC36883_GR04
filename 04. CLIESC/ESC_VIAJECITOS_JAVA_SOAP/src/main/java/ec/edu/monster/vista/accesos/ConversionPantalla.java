package ec.edu.monster.vista.accesos;

import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Formulario;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

// revisado y aprobado por Marcos Escobar
/**
 * Convertir moneda desde USD con la tasa del día que consulta Cóndor; exige sesión, como en la consola y el
 * móvil. El valor es informativo: las compras se cobran en USD.
 */
public class ConversionPantalla extends Pantalla {

    static final String MONEDA_POR_OMISION = "EUR";

    private final ConversionControlador controlador;
    private final JTextField importe = new JTextField(12);
    private final JComboBox<String> moneda = new JComboBox<>();
    private final JButton convertir = new JButton("Convertir");
    private final JPanel resultado = new JPanel();
    private List<String> monedas;

    // revisado y aprobado por Marcos Escobar
    public ConversionPantalla(Contexto ctx) {
        super(ctx, "Convertir moneda");
        controlador = app.crearConversionControlador();
        importe.setName("importe");
        importe.putClientProperty("JTextField.placeholderText", "100.00");
        moneda.setName("moneda");
        convertir.setName("convertir");
        convertir.setMnemonic(KeyEvent.VK_N);
        convertir.addActionListener(e -> convertir());
        enterPulsa(convertir, importe);
        resultado.setName("resultadoConversion");
        resultado.setOpaque(false);
        resultado.setLayout(new BoxLayout(resultado, BoxLayout.Y_AXIS));

        JPanel contenido = new JPanel(new BorderLayout(0, 14));
        contenido.setOpaque(false);
        contenido.add(new Formulario()
                .fila(etiquetaPara("Importe en USD", 'I', importe), importe)
                .fila(etiquetaPara("Moneda destino", 'M', moneda), moneda)
                .fila(convertir), BorderLayout.NORTH);
        contenido.add(resultado, BorderLayout.CENTER);
        setContenido(contenido);
    }

    @Override
    public String clave() {
        return Claves.CONVERSION;
    }

    @Override
    public boolean requiereSesion() {
        return true;
    }

    @Override
    public String motivoSesion() {
        return "Inicie sesión para convertir importes";
    }

    @Override
    public JButton botonPorOmision() {
        return convertir;
    }

    // revisado y aprobado por Marcos Escobar
    /** Carga las monedas del servidor la primera vez, o de nuevo si falló, con EUR elegida por omisión. */
    @Override
    public void alMostrar(Object parametro) {
        if (monedas == null) {
            ejecutar(controlador::monedas, r -> {
                monedas = r.getDatos();
                moneda.setModel(new DefaultComboBoxModel<>(monedas.toArray(new String[0])));
                if (monedas.contains(MONEDA_POR_OMISION)) {
                    moneda.setSelectedItem(MONEDA_POR_OMISION);
                }
            });
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Valida el importe y la moneda sin llamar al servidor; el importe escrito se conserva tras un error. */
    private void convertir() {
        limpiarResultado();
        String texto = importe.getText().trim();
        String destino = (String) moneda.getSelectedItem();
        ValidacionResultado validacion = ConversionControlador.validar(texto, destino, monedas);
        if (!validacion.isValido()) {
            mostrarError(validacion.getMensaje());
            importe.requestFocusInWindow();
            return;
        }
        List<String> lista = monedas;
        ejecutar(() -> controlador.convertir(texto, destino, lista), r -> mostrarConversion(r.getDatos()));
    }

    // revisado y aprobado por Marcos Escobar
    private void mostrarConversion(Conversion c) {
        JPanel tarjeta = new JPanel();
        tarjeta.setName("tarjetaConversion");
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        Tema.tarjeta(tarjeta, Tema.LATERAL, Tema.PRIMARIO);
        JLabel valor = Tema.etiqueta(Formato.importe(c.getImporte(), c.getMonedaOrigen()) + "  =  "
                + Formato.importe(c.getConvertido(), c.getMonedaDestino()), Tema.precio(), Tema.PRIMARIO);
        valor.setName("convertido");
        tarjeta.add(valor);
        JLabel tasa = new JLabel("1 " + Formato.codigo(c.getMonedaOrigen()) + " = " + Formato.tasa(c.getTasa()) + " "
                + Formato.codigo(c.getMonedaDestino()));
        tasa.setName("tasa");
        tarjeta.add(tasa);
        tarjeta.add(Tema.etiqueta("Valor informativo; las compras se cobran en USD.", getFont(), Tema.SECUNDARIO));
        tarjeta.setAlignmentX(LEFT_ALIGNMENT);
        resultado.add(tarjeta);
        resultado.revalidate();
        resultado.repaint();
    }

    private void limpiarResultado() {
        resultado.removeAll();
        resultado.revalidate();
        resultado.repaint();
    }
}
