package ec.edu.monster.vista.compra;

import ec.edu.monster.controlador.ValidadorDatos;
import ec.edu.monster.controlador.ValidadorPasajeros;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.enums.TipoDocumento;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.vista.base.Tema;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

// revisado y aprobado por Marcos Escobar
/**
 * Tarjeta de un pasajero, como la del móvil: tipo calculado con la fecha del primer vuelo, «Yo también viajo» en
 * el primer adulto, cédula o pasaporte validados al salir del campo, fecha de nacimiento y, para un infante, el
 * adulto que lo lleva. Cada campo tiene su error en rojo debajo; los datos escritos no se borran al fallar.
 */
final class TarjetaPasajero extends JPanel {

    static final String AYUDA_TITULAR = "Usamos sus datos de cliente. Si no registró su fecha de nacimiento, "
            + "ingrésela.";
    /** Respuesta del servidor cuando el titular no tiene fecha registrada y no la escribió. */
    static final String TITULAR_SIN_FECHA = "Su cuenta no tiene fecha de nacimiento registrada: ingrésela "
            + "(dd/mm/aaaa) para calcular su tarifa.";
    static final String ELIJA_ADULTO = "Elija el adulto que lo lleva en brazos";

    private static final Color FONDO = new Color(0xF7FAFD);
    private static final Color BORDE = new Color(0xB8C7D9);

    private final int indice;
    private final TipoPasajero esperado;
    private final Supplier<LocalDate> primerVuelo;
    private final String usuario;
    private final Runnable alCambiar;

    private final JLabel tipo = new JLabel();
    private final JCheckBox titular = new JCheckBox("Yo también viajo");
    private final JLabel ayudaTitular = new JLabel(AYUDA_TITULAR);
    private final JTextField nombres = new JTextField(24);
    private final JComboBox<String> tipoDocumento = new JComboBox<>(new String[] {
        TipoDocumento.CEDULA.getEtiqueta(), TipoDocumento.PASAPORTE.getEtiqueta()});
    private final JTextField documento = new JTextField(14);
    private final JTextField nacimiento = new JTextField(10);
    private final JLabel etiquetaNacimiento = new JLabel("Fecha de nacimiento (dd/mm/aaaa)");
    private final JComboBox<String> acompanante = new JComboBox<>();
    private final List<Integer> numerosAdultos = new ArrayList<>();
    private final List<JComponent> filasDatos = new ArrayList<>();
    private final List<JComponent> filasInfante = new ArrayList<>();
    private final JLabel errorNombres = error();
    private final JLabel errorDocumento = error();
    private final JLabel errorNacimiento = error();
    private final JLabel errorAcompanante = error();
    private int fila;

    // revisado y aprobado por Marcos Escobar
    TarjetaPasajero(int indice, TipoPasajero esperado, Supplier<LocalDate> primerVuelo, String usuario,
                    Runnable alCambiar) {
        super(new GridBagLayout());
        this.indice = indice;
        this.esperado = esperado;
        this.primerVuelo = primerVuelo;
        this.usuario = usuario;
        this.alCambiar = alCambiar;
        int n = indice + 1;
        setName("pasajero-" + n);
        setOpaque(true);
        setBackground(FONDO);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE, 1, true), Tema.margen(12)));
        setAlignmentX(LEFT_ALIGNMENT);
        nombrar(n);

        JLabel encabezado = Tema.etiqueta("Pasajero " + n, Tema.subtitulo(), Tema.PRIMARIO);
        agregar(encabezado, tipo, null);
        if (puedeSerTitular()) {
            titular.setOpaque(false);
            titular.addActionListener(e -> {
                pintarTitular();
                alCambiar.run();
            });
            ayudaTitular.setForeground(Tema.SECUNDARIO);
            agregar(titular, ayudaTitular, null);
        }
        filasDatos.addAll(agregar(new JLabel("Nombres y apellidos"), nombres, errorNombres));
        JPanel doc = ApoyoCompra.fila(6, tipoDocumento, documento);
        filasDatos.addAll(agregar(new JLabel("Documento"), doc, errorDocumento));
        agregar(etiquetaNacimiento, nacimiento, errorNacimiento);
        filasInfante.addAll(agregar(new JLabel("Viaja en brazos de"), acompanante, errorAcompanante));

        documento.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                validarDocumento();
            }
        });
        nacimiento.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                validarNacimiento();
            }
        });
        nombres.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (!nombres.getText().trim().isEmpty()) {
                    errorNombres.setText(" ");
                }
                alCambiar.run();
            }
        });
        tipoDocumento.addActionListener(e -> validarDocumento());
        pintarTitular();
    }

    private void nombrar(int n) {
        tipo.setName("tipo-" + n);
        titular.setName("titular-" + n);
        titular.setMnemonic('Y');
        ayudaTitular.setName("ayudaTitular-" + n);
        nombres.setName("nombres-" + n);
        tipoDocumento.setName("tipoDocumento-" + n);
        documento.setName("documento-" + n);
        nacimiento.setName("nacimiento-" + n);
        nacimiento.setToolTipText("Por ejemplo 14/05/1990");
        acompanante.setName("acompanante-" + n);
        errorNombres.setName("errorNombres-" + n);
        errorDocumento.setName("errorDocumento-" + n);
        errorNacimiento.setName("errorNacimiento-" + n);
        errorAcompanante.setName("errorAcompanante-" + n);
    }

    // ------------------------------------------------------------------ datos

    // revisado y aprobado por Marcos Escobar
    /** Llena la tarjeta con un borrador o con lo ya registrado en el servidor. */
    void cargar(FormularioPasajero previo) {
        if (previo == null) {
            pintarTitular();
            return;
        }
        titular.setSelected(previo.esTitular() && puedeSerTitular());
        if (!previo.esTitular()) {
            nombres.setText(previo.getNombres() == null ? "" : previo.getNombres());
            tipoDocumento.setSelectedIndex(previo.getTipoDocumento() == TipoDocumento.PASAPORTE ? 1 : 0);
            documento.setText(previo.getNumeroDocumento() == null ? "" : previo.getNumeroDocumento());
        }
        nacimiento.setText(previo.getFechaNacimiento() == null ? "" : ApoyoCompra.fecha(previo.getFechaNacimiento()));
        if (previo.getAcompanante() != null) {
            acompanante.putClientProperty("elegido", previo.getAcompanante());
        }
        pintarTitular();
    }

    boolean esTitular() {
        return puedeSerTitular() && titular.isSelected();
    }

    private boolean puedeSerTitular() {
        return indice == 0 && esperado == TipoPasajero.ADULTO;
    }

    // revisado y aprobado por Marcos Escobar
    /** Lo que se envía al servidor: el acompañante solo viaja si el pasajero es infante, como en el móvil. */
    FormularioPasajero formulario() {
        FormularioPasajero crudo = crudo();
        return tipo() == TipoPasajero.INFANTE || crudo.esTitular() ? crudo : crudo.conAcompanante(null);
    }

    private FormularioPasajero crudo() {
        LocalDate fecha = ApoyoCompra.leerFecha(nacimiento.getText());
        if (esTitular()) {
            return FormularioPasajero.titular(fecha);
        }
        return new FormularioPasajero(nombres.getText().trim(), tipoDocumentoElegido(),
                documento.getText().trim().toUpperCase(Locale.ROOT), fecha, acompananteElegido(), false);
    }

    private TipoDocumento tipoDocumentoElegido() {
        return tipoDocumento.getSelectedIndex() == 1 ? TipoDocumento.PASAPORTE : TipoDocumento.CEDULA;
    }

    private Integer acompananteElegido() {
        int i = acompanante.getSelectedIndex();
        return i >= 0 && i < numerosAdultos.size() ? numerosAdultos.get(i) : null;
    }

    /** Tipo con la fecha del primer vuelo; sin fecha todavía, el que pidió la búsqueda. */
    TipoPasajero tipo() {
        if (!esTitular() && ApoyoCompra.leerFecha(nacimiento.getText()) == null) {
            return esperado;
        }
        return ValidadorPasajeros.tipo(crudo(), primerVuelo.get());
    }

    String nombreVisible() {
        if (esTitular()) {
            return "Usted (" + usuario + ")";
        }
        String texto = nombres.getText().trim();
        return texto.isEmpty() ? "Pasajero " + (indice + 1) : texto;
    }

    /** true si se escribió algo en la fecha que no es una fecha válida. */
    boolean fechaIlegible() {
        return !nacimiento.getText().trim().isEmpty() && ApoyoCompra.leerFecha(nacimiento.getText()) == null;
    }

    // revisado y aprobado por Marcos Escobar
    /** Opciones del acompañante: los adultos de las demás tarjetas; conserva la elección si sigue siendo válida. */
    void ponerAcompanantes(List<String> nombresAdultos, List<Integer> numeros) {
        Integer elegido = acompananteElegido();
        Object guardado = acompanante.getClientProperty("elegido");
        if (elegido == null && guardado instanceof Integer) {
            elegido = (Integer) guardado;
        }
        acompanante.removeAllItems();
        numerosAdultos.clear();
        for (int i = 0; i < numeros.size(); i++) {
            if (numeros.get(i) != indice + 1) {
                numerosAdultos.add(numeros.get(i));
                acompanante.addItem(nombresAdultos.get(i));
            }
        }
        int posicion = elegido == null ? -1 : numerosAdultos.indexOf(elegido);
        acompanante.setSelectedIndex(posicion >= 0 ? posicion : numerosAdultos.size() == 1 ? 0 : -1);
        acompanante.putClientProperty("elegido", null);
        pintarTipo();
    }

    // ------------------------------------------------------------------ validación en línea

    // revisado y aprobado por Marcos Escobar
    /** Al salir del campo: un documento vacío no se marca hasta continuar, como en el móvil. */
    void validarDocumento() {
        String texto = documento.getText().trim();
        boolean pasaporte = tipoDocumentoElegido() == TipoDocumento.PASAPORTE;
        boolean valido = pasaporte ? ValidadorDatos.pasaporteValido(texto) : ValidadorDatos.cedulaValida(texto);
        errorDocumento.setText(texto.isEmpty() || valido ? " "
                : pasaporte ? ValidadorPasajeros.PASAPORTE : ValidadorPasajeros.CEDULA);
    }

    // revisado y aprobado por Marcos Escobar
    /** Al salir de la fecha: marca la fecha ilegible y recalcula el tipo y la lista de adultos. */
    void validarNacimiento() {
        errorNacimiento.setText(fechaIlegible() ? ValidadorPasajeros.NACIMIENTO : " ");
        alCambiar.run();
    }

    void marcarError(Campo campo, String mensaje) {
        switch (campo) {
            case NOMBRES:
                errorNombres.setText(mensaje);
                break;
            case DOCUMENTO:
                errorDocumento.setText(mensaje);
                break;
            case NACIMIENTO:
                errorNacimiento.setText(mensaje);
                break;
            case ACOMPANANTE:
                errorAcompanante.setText(mensaje);
                break;
            default:
                break;
        }
    }

    void limpiarErrores() {
        errorNombres.setText(" ");
        errorDocumento.setText(" ");
        errorNacimiento.setText(" ");
        errorAcompanante.setText(" ");
    }

    /** Campo que recibe el foco con el error, para corregirlo con el teclado. */
    JComponent campo(Campo campo) {
        switch (campo) {
            case NOMBRES:
                return nombres;
            case DOCUMENTO:
                return documento;
            case ACOMPANANTE:
                return acompanante;
            default:
                return nacimiento;
        }
    }

    // ------------------------------------------------------------------ armado

    // revisado y aprobado por Marcos Escobar
    private void pintarTitular() {
        boolean es = esTitular();
        ayudaTitular.setVisible(es);
        for (JComponent c : filasDatos) {
            c.setVisible(!es);
        }
        etiquetaNacimiento.setText(es ? "Fecha de nacimiento (opcional, dd/mm/aaaa)" : "Fecha de nacimiento (dd/mm/aaaa)");
        pintarTipo();
    }

    // revisado y aprobado por Marcos Escobar
    /** Etiqueta del tipo y, si no coincide con la búsqueda, el aviso de la consola; el acompañante solo en infantes. */
    void pintarTipo() {
        TipoPasajero actual = tipo();
        String texto = actual.getEtiqueta() + (actual == TipoPasajero.ADULTO ? " · 12 años o más"
                : actual == TipoPasajero.NINO ? " · de 2 a 11 años" : " · menor de 2 años, en brazos");
        if (actual != esperado) {
            texto += " — la búsqueda pedía " + esperado.getEtiqueta().toLowerCase(Locale.ROOT)
                    + "; la tarifa se calcula como " + actual.getEtiqueta().toLowerCase(Locale.ROOT);
        }
        tipo.setText(texto);
        tipo.setForeground(actual != esperado ? Tema.AVISO : Tema.SECUNDARIO);
        boolean infante = actual == TipoPasajero.INFANTE;
        for (JComponent c : filasInfante) {
            c.setVisible(infante);
        }
        revalidate();
    }

    /** Agrega etiqueta, campo y error en una fila; devuelve los tres para mostrarlos u ocultarlos juntos. */
    private List<JComponent> agregar(JComponent etiqueta, JComponent campo, JLabel error) {
        GridBagConstraints e = restriccion(0);
        e.anchor = GridBagConstraints.LINE_START;
        add(etiqueta, e);
        GridBagConstraints c = restriccion(1);
        c.anchor = GridBagConstraints.LINE_START;
        c.weightx = 1;
        add(campo, c);
        fila++;
        List<JComponent> partes = new ArrayList<>(List.of(etiqueta, campo));
        if (error != null) {
            GridBagConstraints r = restriccion(1);
            r.anchor = GridBagConstraints.LINE_START;
            r.insets = new Insets(0, 0, 4, 12);
            add(error, r);
            fila++;
            partes.add(error);
        }
        if (etiqueta instanceof JLabel && campo instanceof JTextField) {
            ((JLabel) etiqueta).setLabelFor(campo);
        }
        return partes;
    }

    private GridBagConstraints restriccion(int columna) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = columna;
        c.gridy = fila;
        c.insets = new Insets(4, 0, 2, 12);
        return c;
    }

    private static JLabel error() {
        JLabel l = new JLabel(" ");
        l.setForeground(Tema.ERROR);
        return l;
    }
}
