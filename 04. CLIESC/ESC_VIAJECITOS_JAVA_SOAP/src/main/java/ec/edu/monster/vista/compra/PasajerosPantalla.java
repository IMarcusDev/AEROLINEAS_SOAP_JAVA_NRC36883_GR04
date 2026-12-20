package ec.edu.monster.vista.compra;

import ec.edu.monster.controlador.ValidadorPasajeros;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.ErrorPasajero;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.enums.TipoDocumento;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

// revisado y aprobado por Marcos Escobar
/**
 * Registrar Pasajeros, con las reglas del móvil y la consola: una tarjeta por pasajero de la búsqueda (1 a 9),
 * «Yo también viajo» en el primer adulto, cédula o pasaporte validados al salir del campo, tipo calculado con la
 * fecha del primer vuelo y el adulto que lleva a cada infante. La lista se valida en el equipo antes de enviarla;
 * «Atrás» conserva el carrito y el borrador para «Retomar».
 */
public class PasajerosPantalla extends PantallaCompra {

    private final JPanel lista = new JPanel();
    private final JLabel primerVuelo = new JLabel();
    private final JButton atras = new JButton("Atrás");
    private final JButton continuar = new JButton("Continuar a los asientos");
    private final List<TarjetaPasajero> tarjetas = new ArrayList<>();

    // revisado y aprobado por Marcos Escobar
    public PasajerosPantalla(Contexto ctx) {
        super(ctx, "Pasajeros");
        atras.setName("atras");
        continuar.setName("continuar");
        atras.setMnemonic(KeyEvent.VK_T);
        continuar.setMnemonic(KeyEvent.VK_C);
        atras.addActionListener(e -> atras());
        continuar.addActionListener(e -> continuar());
        primerVuelo.setName("primerVuelo");
        primerVuelo.setForeground(Tema.SECUNDARIO);
        primerVuelo.setAlignmentX(LEFT_ALIGNMENT);

        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        lista.setOpaque(false);
        JPanel columna = new JPanel(new BorderLayout());
        columna.setOpaque(false);
        columna.add(lista, BorderLayout.NORTH);
        JScrollPane desplazable = new JScrollPane(columna);
        desplazable.setBorder(null);
        desplazable.getVerticalScrollBar().setUnitIncrement(16);

        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setOpaque(false);
        contenido.add(primerVuelo, BorderLayout.NORTH);
        contenido.add(desplazable, BorderLayout.CENTER);
        contenido.add(ApoyoCompra.fila(10, atras, continuar), BorderLayout.SOUTH);
        setContenido(contenido);
    }

    @Override
    public String clave() {
        return Claves.PASAJEROS;
    }

    @Override
    public JButton botonPorOmision() {
        return continuar;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void alMostrar(Object parametro) {
        if (sinCarrito()) {
            return;
        }
        Carrito actual = carrito.actual();
        primerVuelo.setText("Primer vuelo: " + Formato.fechaLarga(carrito.primerVuelo())
                + ". El tipo de pasajero se calcula con esa fecha.");
        armarTarjetas(actual);
        if (actual.getAviso() != null && !actual.getAviso().isEmpty()) {
            mostrarAviso(actual.getAviso());
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Borrador local, pasajeros ya registrados en el servidor o tarjetas vacías según la búsqueda, como la consola. */
    private void armarTarjetas(Carrito actual) {
        List<FormularioPasajero> previos = app.getCarrito().getBorrador();
        if (previos == null && !actual.getPasajeros().isEmpty()) {
            previos = new ArrayList<>();
            for (Pasajero p : actual.getPasajeros()) {
                previos.add(new FormularioPasajero(p.getNombres(), TipoDocumento.desde(p.getTipoDocumento()),
                        p.getNumeroDocumento(), p.getFechaNacimiento(), p.getAcompanante(), p.esTitular()));
            }
        }
        List<TipoPasajero> esperados = esperados();
        int total = previos != null ? previos.size() : esperados.size();
        String usuario = app.getSesion().estaAutenticado() ? app.getSesion().getSesion().getUsuario() : "";
        tarjetas.clear();
        lista.removeAll();
        for (int i = 0; i < total; i++) {
            TipoPasajero esperado = i < esperados.size() ? esperados.get(i) : TipoPasajero.ADULTO;
            TarjetaPasajero tarjeta = new TarjetaPasajero(i, esperado, carrito::primerVuelo, usuario,
                    this::actualizarAcompanantes);
            tarjeta.cargar(previos == null ? null : previos.get(i));
            tarjetas.add(tarjeta);
            lista.add(tarjeta);
            lista.add(Box.createVerticalStrut(10));
        }
        actualizarAcompanantes();
        lista.revalidate();
        lista.repaint();
    }

    private List<TipoPasajero> esperados() {
        SolicitudBusqueda solicitud = app.getViaje().getSolicitud();
        ConteoPasajeros conteo = solicitud == null ? ConteoPasajeros.unAdulto() : solicitud.getPasajeros();
        List<TipoPasajero> esperados = new ArrayList<>();
        for (int i = 0; i < conteo.getAdultos(); i++) {
            esperados.add(TipoPasajero.ADULTO);
        }
        for (int i = 0; i < conteo.getNinos(); i++) {
            esperados.add(TipoPasajero.NINO);
        }
        for (int i = 0; i < conteo.getInfantes(); i++) {
            esperados.add(TipoPasajero.INFANTE);
        }
        return esperados;
    }

    // revisado y aprobado por Marcos Escobar
    /** Los adultos de todas las tarjetas, para el selector «Viaja en brazos de» de los infantes. */
    private void actualizarAcompanantes() {
        List<String> nombres = new ArrayList<>();
        List<Integer> numeros = new ArrayList<>();
        for (int i = 0; i < tarjetas.size(); i++) {
            if (tarjetas.get(i).tipo() == TipoPasajero.ADULTO) {
                numeros.add(i + 1);
                nombres.add((i + 1) + ". " + tarjetas.get(i).nombreVisible());
            }
        }
        for (TarjetaPasajero t : tarjetas) {
            t.ponerAcompanantes(nombres, numeros);
        }
    }

    private List<FormularioPasajero> formularios() {
        List<FormularioPasajero> envio = new ArrayList<>();
        for (TarjetaPasajero t : tarjetas) {
            envio.add(t.formulario());
        }
        return envio;
    }

    // ------------------------------------------------------------------ acciones

    // revisado y aprobado por Marcos Escobar
    /** Vuelve a la búsqueda conservando el carrito y el borrador, como «Volver» en la consola. */
    private void atras() {
        app.getCarrito().setBorrador(formularios());
        navegador().mostrar(Claves.BUSCAR);
    }

    // revisado y aprobado por Marcos Escobar
    /** Valida en el equipo y registra en el servidor; el borrador se guarda antes por si vence la sesión. */
    private void continuar() {
        for (TarjetaPasajero t : tarjetas) {
            t.limpiarErrores();
        }
        for (int i = 0; i < tarjetas.size(); i++) {
            if (tarjetas.get(i).fechaIlegible()) {
                marcar(new ErrorPasajero(i, Campo.NACIMIENTO, ValidadorPasajeros.NACIMIENTO));
                return;
            }
        }
        List<FormularioPasajero> envio = formularios();
        ErrorPasajero error = carrito.validar(envio);
        if (error != null) {
            marcar(error);
            return;
        }
        app.getCarrito().setBorrador(envio);
        ejecutar(() -> carrito.registrarPasajeros(envio), r -> {
            app.getCarrito().setBorrador(null);
            navegador().mostrar(Claves.ASIENTOS, "Pasajeros registrados");
        }, r -> {
            if (ValidadorPasajeros.NACIMIENTO.equals(r.getMensaje()) && !tarjetas.isEmpty()
                    && tarjetas.get(0).esTitular() && envio.get(0).getFechaNacimiento() == null) {
                marcar(new ErrorPasajero(0, Campo.NACIMIENTO, TarjetaPasajero.TITULAR_SIN_FECHA));
                mostrarError("Pasajero 1: " + r.getMensaje());
                return;
            }
            falloCompra(r);
        });
    }

    // revisado y aprobado por Marcos Escobar
    /** Error en rojo bajo el campo de la tarjeta y arriba con el número del pasajero; el foco va al campo. */
    private void marcar(ErrorPasajero error) {
        int i = error.getIndice();
        if (i < 0 || i >= tarjetas.size()) {
            mostrarError(error.getMensaje());
            return;
        }
        TarjetaPasajero tarjeta = tarjetas.get(i);
        tarjeta.marcarError(error.getCampo(), error.getMensaje());
        mostrarError("Pasajero " + (i + 1) + ": " + error.getMensaje());
        tarjeta.campo(error.getCampo()).requestFocusInWindow();
        tarjeta.scrollRectToVisible(new Rectangle(tarjeta.getSize()));
    }

    /** Tarjetas visibles, para las pruebas y la accesibilidad. */
    public int cantidadPasajeros() {
        return tarjetas.size();
    }
}
